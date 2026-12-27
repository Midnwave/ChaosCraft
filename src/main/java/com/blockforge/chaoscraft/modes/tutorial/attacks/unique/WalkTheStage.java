package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Walking the graduation stage: pose on each gold cross long enough to be photographed, past the
 * sweeping spotlights and the trapdoors that open under dawdlers.
 */
class WalkTheStage extends LessonJob {
    private static final float[][] MARKS = {{-2.8f, 3}, {2.5f, 6.5f}, {0, 10}};
    /** The spotlights sweep between the crosses, so posing is safe and walking on is not. */
    private static final float[] ROWS = {1, 4.75f, 8.25f};

    private Bone stageBones, head, diploma;
    private Bone[] crosses, lights, traps;
    private final Drops doors = new Drops();
    private float turn, sweep;
    private final float[] phase = new float[3];
    private int hold, filled, mark, trapGap, posedAt = -100;

    @Override
    protected void make() {
        hold = beat(stage.option("pose-ticks"), 18);
        trapGap = beat(stage.option("trapdoor-gap"), 40);
        turn = (float) (Math.PI * 2 / 90) * stage.speed();
        sweep = stage.option("sweep");
        for (int i = 0; i < 3; i++) phase[i] = stage.random.nextFloat() * 6.28f;

        stageBones = bone();
        for (int k = 0; k < 6; k++) stageBones.add(School.box("spruce_planks", 0, 0.02f, k * 2.1f, 9f, 0.04f, 2.0f));
        stageBones.add(School.box("red_wool", 0, 0.05f, 5.2f, 1.6f, 0.04f, 12.6f));
        for (float row : ROWS) stageBones.add(School.box("yellow_concrete", 0, 0.06f, row, 9f, 0.04f, 0.14f));
        for (int side = -1; side <= 1; side += 2) {
            stageBones.add(School.box("red_wool", side * 4.8f, 2.8f, 11.2f, 1.6f, 5.6f, 0.5f));
            stageBones.add(School.box("stripped_oak_log", side * 5.8f, 3.0f, 11.2f, 0.4f, 6.0f, 0.4f));
        }
        stageBones.add(School.box("red_wool", 0, 5.9f, 11.2f, 11.6f, 0.9f, 0.55f));
        stageBones.add(School.box("gold_block", 0, 5.9f, 10.85f, 1.2f, 0.6f, 0.1f));
        head = School.teacher(bone(), 1.15f, "red_wool");
        diploma = bone();
        diploma.add(School.box("white_concrete", 0, 0, 0, 0.9f, 0.24f, 0.24f));
        diploma.add(School.box("red_concrete", 0, 0, 0, 0.16f, 0.28f, 0.28f));
        crosses = new Bone[3];
        lights = new Bone[3];
        traps = new Bone[2];
        for (int i = 0; i < 3; i++) {
            crosses[i] = bone();
            for (int k = -1; k <= 1; k += 2) {
                crosses[i].add(School.box("gold_block", 0, 0.09f, 0, 0.24f, 0.05f, 1.5f).rotY(k * Math.PI / 4));
            }
            lights[i] = bone();
            for (Part part : Shapes.disc("yellow_stained_glass", 1.1f, 0.08f, 0.14f, 3)) lights[i].add(part.ghost());
            lights[i].add(School.box("polished_blackstone", 0, 6.2f, 0, 0.8f, 0.8f, 0.8f));
            lights[i].add(School.box("glowstone", 0, 5.75f, 0, 0.6f, 0.15f, 0.6f));
        }
        for (int i = 0; i < traps.length; i++) {
            traps[i] = bone().add(School.box("black_concrete", 0, 0.1f, 0, 1.7f, 0.05f, 1.7f));
        }
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    @Override
    protected int window() {
        return 3 * (Math.round(stage.option("pose-ticks")) + 100) + 120;
    }

    @Override
    protected String task() {
        return "Walk the stage: pose on each gold cross";
    }

    @Override
    protected void work(int t, Frame f) {
        if (t >= stage.warn() + 10 && (t - stage.warn() - 10) % trapGap == 0) {
            doors.add(stage.target.pos.x, stage.target.pos.z, fit(1.05f), t + 30);
        }
        if (t < stage.warn() || mark >= 3) return;
        Actor p = stage.target;
        if (p.air < 1.3f && p.distanceXZ(MARKS[mark][0], MARKS[mark][1]) <= 1.1f) {
            filled++;
            if (filled % 6 == 0) f.sound("block.note_block.hat", MARKS[mark][0], 1, MARKS[mark][1], 2f, 1 + filled / (float) hold);
        }
        if (filled >= hold) {
            filled = 0;
            mark++;
            posedAt = t;
        }
    }

    private float lightX(int i, int t) {
        return sin(t * turn + phase[i]) * sweep;
    }

    @Override
    protected List<Hit> hazards(int t) {
        List<Hit> hits = new ArrayList<>(doors.hits(t));
        for (int i = 0; i < 3; i++) hits.add(new Hit.Circle(lightX(i, t), ROWS[i], fit(1.05f), 0, 4));
        return hits;
    }

    @Override
    protected boolean done() {
        return mark >= 3;
    }

    @Override
    protected void show(int t, Frame f) {
        float down = sunk(t);
        f.bone(stageBones).at(0, -down, 0);
        f.bone(head).at(0, -down, 11.9f).rotY(Math.PI);
        for (int i = 0; i < 3; i++) {
            float pulse = i == mark && running(t) ? 1 + sin(t * 0.25) * 0.15f : 0.7f;
            if (i < mark) hide(f, crosses[i]);
            else f.bone(crosses[i]).at(MARKS[i][0], -down * 0.2f, MARKS[i][1]).scale(pulse, 1, pulse);
            if (succeeded()) hide(f, lights[i]);
            else f.bone(lights[i]).at(lightX(i, t), down, ROWS[i]);
        }
        if (mark < 3 && t % 4 == 0 && filled > 0) {
            float full = filled / (float) hold;
            for (int i = 0; i < Math.round(full * 14); i++) {
                double a = Math.PI * 2 * i / 14;
                f.dust(0xFFE030, MARKS[mark][0] + sin(a) * 0.9f, 0.3f, MARKS[mark][1] + cos(a) * 0.9f, 1, 0, 1.3f);
            }
        }
        for (int i = 0; i < traps.length; i++) hide(f, traps[i]);
        doors.show(t, f, "spruce_trapdoor");
        if (t == posedAt && posedAt > 0) {
            f.sound("item.spyglass.use", 0, 2, 8, 3f, 0.7f);
            f.particle("FLASH", MARKS[mark - 1][0], 2, MARKS[mark - 1][1], 1, 0);
            if (!succeeded()) f.notice("Click! Next cross", GOOD);
        }
        Actor p = stage.target;
        if (succeeded()) {
            float give = smooth((t - succeededAt()) / 20f);
            f.bone(diploma).at(lerp(0, p.pos.x, give), 2.0f, lerp(11.2f, p.pos.z + 0.8f, give)).rotZ(give * 6.28);
        } else {
            f.bone(diploma).at(0.9f, 1.7f - down, 11.3f);
        }
        if (passed(t)) {
            f.notice("Your diploma. Well done!", GOOD);
            f.sound("ui.toast.challenge_complete", p.pos.x, 2, p.pos.z, 2f, 1.2f);
            f.particle("FIREWORK", 0, 4, 9, 50, 2f);
            starAll(f);
        }
    }

    @Override
    protected Coach goal(int t, Actor me) {
        if (mark >= 3) return Coach.NONE;
        float x = MARKS[mark][0];
        float z = MARKS[mark][1];
        return me.distanceXZ(x, z) < 0.4f ? rest("Hold that pose") : Coach.run(x, z, "On to the next cross");
    }
}
