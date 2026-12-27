package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Getting dressed for graduation: step up to the gown, cap, scroll and medal in the order the mirror
 * shows, while the tailor's measuring tape whirls round your ankles.
 */
class GownAndCap extends LessonJob {
    private static final String[] NAMES = {"gown", "cap", "scroll", "medal"};
    private static final String[] TINTS = {"purple_concrete", "black_concrete", "white_concrete", "gold_block"};

    private final float[][] stands = new float[4][];
    private Bone[] racks, swatches;
    private Bone mirror, tape, marker;
    private int[] order;
    private int step, mistakes, on = -1, wrongAt = -100, stepAt = -100;
    private float spin, phase;

    @Override
    protected void make() {
        int steps = Math.round(stage.option("steps"));
        spin = 0.042f * stage.option("tape-speed") * stage.speed();
        phase = stage.random.nextFloat() * 6.28f;
        order = new int[steps];
        for (int i = 0; i < steps; i++) {
            order[i] = i == 0 ? stage.random.nextInt(4) : (order[i - 1] + 1 + stage.random.nextInt(3)) % 4;
        }
        racks = new Bone[4];
        for (int i = 0; i < 4; i++) {
            stands[i] = polar(Math.PI / 4 + i * Math.PI / 2, 6.5f);
            Bone b = bone();
            for (Part part : Shapes.disc("spruce_planks", 1.1f, 0.12f, 0.06f, 3)) b.add(part.ghost());
            b.add(School.box("stripped_oak_log", 0, 1.2f, 0.6f, 0.2f, 2.4f, 0.2f));
            if (i == 0) {
                b.add(School.box("purple_wool", 0, 1.3f, 0.45f, 1.0f, 1.6f, 0.25f));
                b.add(School.box("purple_wool", -0.65f, 1.6f, 0.45f, 0.3f, 1.0f, 0.22f).rotZ(-0.35));
                b.add(School.box("purple_wool", 0.65f, 1.6f, 0.45f, 0.3f, 1.0f, 0.22f).rotZ(0.35));
                b.add(School.box("gold_block", 0, 1.5f, 0.3f, 0.18f, 1.1f, 0.06f));
            } else if (i == 1) {
                School.cap(b, "black_concrete", "gold_block", 2.55f, 1.1f);
            } else if (i == 2) {
                b.add(School.box("white_concrete", 0, 2.4f, 0.4f, 1.5f, 0.4f, 0.4f));
                b.add(School.box("red_concrete", 0, 2.4f, 0.4f, 0.25f, 0.45f, 0.45f));
            } else {
                b.add(School.box("red_wool", -0.2f, 2.0f, 0.45f, 0.16f, 0.9f, 0.08f).rotZ(0.4));
                b.add(School.box("blue_wool", 0.2f, 2.0f, 0.45f, 0.16f, 0.9f, 0.08f).rotZ(-0.4));
                b.add(School.box("gold_block", 0, 1.45f, 0.42f, 0.6f, 0.6f, 0.14f));
                b.add(School.box("gold_block", 0, 1.45f, 0.43f, 0.6f, 0.6f, 0.13f).rotZ(Math.PI / 4));
            }
            racks[i] = b;
        }
        mirror = bone();
        mirror.add(School.box("light_blue_stained_glass", 0, 4.6f, 0.15f, steps * 1.1f + 0.6f, 1.6f, 0.12f));
        mirror.add(School.box("gold_block", 0, 5.5f, 0.1f, steps * 1.1f + 0.9f, 0.2f, 0.25f));
        mirror.add(School.box("gold_block", 0, 3.7f, 0.1f, steps * 1.1f + 0.9f, 0.2f, 0.25f));
        swatches = new Bone[steps];
        for (int i = 0; i < steps; i++) {
            swatches[i] = bone().add(School.box(TINTS[order[i]], 0, 0, 0, 0.8f, 0.8f, 0.14f));
        }
        marker = bone();
        marker.add(School.box("lime_concrete", 0, 0, 0, 0.4f, 0.4f, 0.1f).rotZ(Math.PI / 4));
        tape = bone();
        for (int i = 0; i < 9; i++) {
            tape.add(School.box(i % 2 == 0 ? "yellow_concrete" : "white_concrete", 0, 0.28f, 3f + i, 0.3f, 0.22f, 1f));
        }
    }

    private float swatch(int i) {
        return (i - (order.length - 1) / 2f) * 1.1f;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected int window() {
        return Math.round(stage.option("steps")) * 60 + 160;
    }

    @Override
    protected String task() {
        return "Get dressed in the order in the mirror";
    }

    @Override
    protected void work(int t, Frame f) {
        int now = -1;
        for (int i = 0; i < 4; i++) {
            if (stage.target.air < 1.3f && stage.target.distanceXZ(stands[i][0], stands[i][1]) <= 1.15f) now = i;
        }
        if (now >= 0 && now != on && t >= stage.warn()) {
            if (now == order[step]) {
                step++;
                stepAt = t;
                f.sound("item.armor.equip_leather", stands[now][0], 1, stands[now][1], 3f, 0.9f + step * 0.1f);
                if (step < order.length) f.notice("On goes the " + NAMES[now], GOOD);
                step = Math.min(step, order.length);
            } else {
                if (step > 0) f.notice("Not the " + NAMES[now] + " yet! Start again", BAD);
                f.sound("block.note_block.bass", stands[now][0], 1, stands[now][1], 3f, 0.6f);
                step = 0;
                mistakes++;
                wrongAt = t;
            }
        }
        on = now;
    }

    private float angle(int t) {
        return phase + (t - stage.warn()) * spin;
    }

    @Override
    protected List<Hit> hazards(int t) {
        float a = angle(t);
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Lane(sin(a) * 2.8f, cos(a) * 2.8f, sin(a) * 11, cos(a) * 11, 0.3f, 0, 0.5f));
        return hits;
    }

    @Override
    protected boolean done() {
        return step >= order.length;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        for (int i = 0; i < 4; i++) {
            float yaw = (float) Math.atan2(stands[i][0], stands[i][1]);
            float shake = t - wrongAt < 10 && on == i ? sin(t * 2) * 0.15f : 0;
            f.bone(racks[i]).at(stands[i][0] + shake, -down, stands[i][1]).rotY(yaw);
        }
        f.bone(mirror).at(0, -down, 9.6f);
        for (int i = 0; i < order.length; i++) {
            float pop = i < step ? 0.6f : 1;
            f.bone(swatches[i]).at(swatch(i), 4.6f - down, 9.4f).scale(pop);
        }
        if (step < order.length) f.bone(marker).at(swatch(step), 3.9f - down + sin(t * 0.2) * 0.1f, 9.3f);
        else hide(f, marker);
        if (running(t) && t >= stage.warn() - 30) {
            float a = angle(t);
            f.bone(tape).at(0, -down, 0).rotY(a);
            if (t % 12 == 0 && t >= stage.warn()) f.sound("item.spyglass.use", sin(a) * 6, 0.5f, cos(a) * 6, 1.5f, 1.8f);
            if (t < stage.warn() && t % 4 == 0) {
                f.warn(new Hit.Lane(sin(angle(stage.warn())) * 2.8f, cos(angle(stage.warn())) * 2.8f,
                        sin(angle(stage.warn())) * 11, cos(angle(stage.warn())) * 11, 0.3f, 0, 0.5f), 0xFFE030);
            }
        } else {
            hide(f, tape);
        }
        if (t == stepAt) f.particle("END_ROD", stage.target.pos.x, 1.4f, stage.target.pos.z, 25, 0.5f);
        if (passed(t)) {
            f.notice(mistakes == 0 ? "Dressed perfectly!" : "Ready to graduate", GOOD);
            starAll(f);
        }
        if (succeeded() && mistakes == 0 && t == succeededAt() + 8) starAll(f);
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (step >= order.length) return Coach.NONE;
        if (t < stage.warn()) return rest("Read the mirror");
        float[] s = stands[order[step]];
        return me.distanceXZ(s[0], s[1]) < 0.5f ? rest("Next one") : Coach.run(s[0], s[1], "Fetch the " + NAMES[order[step]]);
    }
}
