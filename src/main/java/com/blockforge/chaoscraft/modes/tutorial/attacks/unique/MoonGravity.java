package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The lesson on Blue Moon's light gravity: great slow moon waves are too wide for an ordinary jump.
 * Stand on the lit crater and let it toss you over. A star floats above some of the others.
 */
class MoonGravity extends DodgeScript {
    private static final float PAD = 4.5f;
    private static final float TOSS = 0.66f;
    private static final float REACH = 11f;
    private static final int SEGMENTS = 40;

    private final float[][] pads = new float[4][];
    private Bone[] craters, lamps, waveBones, starBones;
    private Bone lander;
    private int[] fire, pad, bonus, start;
    private float speed, width;

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, 9));
        int waves = Math.round(stage.option("waves"));
        speed = 0.2f * Math.max(0.9f, Math.min(1.25f, stage.speed()));
        width = 1.5f * Math.max(0.9f, Math.min(1.15f, stage.size()));
        int period = Math.max(70, Math.round(stage.option("wave-gap") / stage.speed()));
        fire = new int[waves];
        pad = new int[waves];
        bonus = new int[waves];
        start = new int[waves];
        int at = stage.random.nextInt(4);
        for (int i = 0; i < waves; i++) {
            at = (at + (stage.random.nextBoolean() ? 1 : 3)) % 4;
            pad[i] = at;
            // Every other wave a second crater fires too, with a star over it
            bonus[i] = i % 2 == 1 && i < 4 ? (at + 2) % 4 : -1;
            fire[i] = stage.warn() + 24 + i * period;
            start[i] = (int) Math.floor(fire[i] + 2 - (PAD - width / 2 - Actor.RADIUS) / speed);
        }
        craters = new Bone[4];
        lamps = new Bone[4];
        starBones = new Bone[4];
        for (int k = 0; k < 4; k++) {
            double a = Math.PI / 4 + k * Math.PI / 2;
            pads[k] = new float[]{sin(a) * PAD, cos(a) * PAD};
            craters[k] = bone();
            for (Part part : Shapes.ring("end_stone", 1.25f, 18, 0.4f, 0.22f, 0.11f)) craters[k].add(part.ghost());
            for (Part part : Shapes.disc("light_gray_concrete", 1.0f, 0.06f, 0.03f, 3)) craters[k].add(part.ghost());
            lamps[k] = bone();
            for (Part part : Shapes.disc("sea_lantern", 0.85f, 0.12f, 0.08f, 3)) lamps[k].add(part.ghost().glow(0x80D0FF));
            starBones[k] = bone();
            starBones[k].add(School.box("gold_block", 0, 0, 0, 0.55f, 0.55f, 0.14f));
            starBones[k].add(School.box("gold_block", 0, 0, 0.01f, 0.55f, 0.55f, 0.14f).rotZ(Math.PI / 4));
        }
        lander = bone();
        for (int k = 0; k < 4; k++) {
            double a = k * Math.PI / 2;
            lander.add(Shapes.beam("iron_block", new org.joml.Vector3f(sin(a) * 1.3f, 0, cos(a) * 1.3f),
                    new org.joml.Vector3f(sin(a) * 0.55f, 1.1f, cos(a) * 0.55f), 0.14f).ghost());
        }
        lander.add(School.box("gold_block", 0, 1.5f, 0, 1.3f, 0.9f, 1.3f));
        lander.add(School.box("iron_block", 0, 2.3f, 0, 0.9f, 0.7f, 0.9f).rotY(Math.PI / 4));
        lander.add(School.box("iron_block", 0, 3.1f, 0, 0.1f, 1.0f, 0.1f));
        lander.add(School.box("light_blue_concrete", 0.35f, 3.4f, 0, 0.6f, 0.4f, 0.06f));
        waveBones = new Bone[2];
        for (int w = 0; w < waveBones.length; w++) {
            waveBones[w] = bone();
            for (int i = 0; i < SEGMENTS; i++) {
                double a = Math.PI * 2 * i / SEGMENTS;
                waveBones[w].add(School.box("light_blue_stained_glass", sin(a), 0.22f, cos(a), 0.162f, 0.44f, 0.04f)
                        .rotY(a));
            }
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9);
    }

    @Override
    public int duration() {
        return fire[fire.length - 1] + 56;
    }

    @Override
    protected void frame(int t, Frame f) {
        float down = 6 * (1 - smooth(t / 18f));
        f.bone(lander).at(0, -down, 0);
        for (int k = 0; k < 4; k++) {
            f.bone(craters[k]).at(pads[k][0], -down, pads[k][1]);
            f.bone(lamps[k]).hide();
            f.bone(starBones[k]).hide();
        }
        for (Bone wave : waveBones) f.bone(wave).hide();
        if (t == 4) f.notice("Lesson: moon gravity. Ride the lit crater over each wave", 0x80D0FF);
        for (int i = 0; i < fire.length; i++) {
            float radius = (t - start[i]) * speed;
            if (t >= start[i] && radius <= REACH) {
                f.hit(new Hit.Ring(0, 0, radius, width, 0, 0.5f));
                Bone wave = waveBones[i % waveBones.length];
                Frame.State state = f.bone(wave);
                state.visible = true;
                state.at(0, 0, 0).scale(radius, 1, radius);
                if (t % 6 == 0) f.particle("END_ROD", 0, 0.4f, radius, 6, 0.6f);
                if (t == start[i]) f.sound("block.conduit.activate", 0, 1, 0, 3f, 0.7f);
            }
            int lit = fire[i] - 50;
            if (t < lit || t > fire[i] + 4) continue;
            for (int k : new int[]{pad[i], bonus[i]}) {
                if (k < 0) continue;
                float x = pads[k][0];
                float z = pads[k][1];
                float rise = t >= fire[i] ? (t - fire[i]) * 0.3f : sin(t * 0.3) * 0.04f;
                f.bone(lamps[k]).at(x, rise, z).rotY(t * 0.1);
                if (t % 4 == 0 && t < fire[i]) f.warn(new Hit.Circle(x, z, 1.0f, 0, 3), 0x60C0FF);
                if (t == fire[i]) {
                    f.push(x, z, 1.0f, 0, TOSS, 0);
                    f.sound("block.piston.extend", x, 0.5f, z, 2f, 1.5f);
                    f.particle("END_ROD", x, 0.5f, z, 20, 0.5f);
                } else if (fire[i] - t <= 30 && (fire[i] - t) % 10 == 0) {
                    f.sound("block.note_block.chime", x, 1, z, 2f, 1.6f - (fire[i] - t) / 60f);
                }
            }
        }
        for (int i = 0; i < fire.length; i++) {
            int k = bonus[i];
            if (k < 0 || t < fire[i] - 50 || t > fire[i] + 14) continue;
            boolean caught = false;
            for (Actor actor : stage.actors) {
                if (t > fire[i] && actor.air > 1.2f && actor.distanceXZ(pads[k][0], pads[k][1]) < 1.3f) {
                    LessonJob.star(f, actor);
                    caught = true;
                }
            }
            if (caught) bonus[i] = -1;
            else f.bone(starBones[k]).at(pads[k][0], 2.6f, pads[k][1]).rotY(t * 0.15);
        }
        if (t == duration() - 20) {
            f.notice("Under a Blue Moon every jump turns floaty", 0x80FF80);
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int i = 0; i < fire.length; i++) {
            if (t > fire[i] + 16) continue;
            float[] p = pads[pad[i]];
            return Coach.run(p[0], p[1], "Stand in the middle of the lit crater");
        }
        return Coach.NONE;
    }
}
