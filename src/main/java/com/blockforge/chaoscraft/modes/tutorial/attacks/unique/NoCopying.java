package com.blockforge.chaoscraft.modes.tutorial.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Exam rules: no copying. When the bell goes, everyone must be sitting (sneaking) at a lit desk of
 * their own, well away from anyone else. The lit desks change every time.
 */
class NoCopying extends DodgeScript {
    private static final int DESKS = 6;

    private final float[][] desks = new float[DESKS][];
    private Bone[] furniture, lamps, rolls;
    private Bone teacher;
    private int[][] lit;
    private int gap, first;
    private final Set<UUID> caught = new HashSet<>();
    /** Each slap: where, and on which tick. */
    private final List<float[]> slapped = new ArrayList<>();

    @Override
    protected void build() {
        rail(Fence.circle(0, 0, 11));
        int rounds = Math.round(stage.option("rounds"));
        gap = Math.max(52, Math.round(stage.option("seat-ticks") / stage.speed()));
        first = stage.warn() + 24;
        lit = new int[rounds][];
        List<Integer> all = new ArrayList<>();
        for (int i = 0; i < DESKS; i++) all.add(i);
        for (int r = 0; r < rounds; r++) {
            Collections.shuffle(all, stage.random);
            lit[r] = new int[DESKS];
            for (int i = 0; i < DESKS; i++) lit[r][i] = all.get(i);
        }
        double base = stage.random.nextDouble() * Math.PI * 2;
        furniture = new Bone[DESKS];
        lamps = new Bone[DESKS];
        for (int i = 0; i < DESKS; i++) {
            double a = base + Math.PI * 2 * i / DESKS;
            desks[i] = new float[]{sin(a) * 7, cos(a) * 7};
            Bone b = bone();
            b.add(School.box("oak_planks", 0, 0.95f, 0.75f, 1.6f, 0.14f, 0.9f));
            for (int k = -1; k <= 1; k += 2) {
                b.add(School.box("stripped_oak_log", k * 0.68f, 0.45f, 0.75f, 0.14f, 0.9f, 0.7f));
            }
            b.add(School.box("white_concrete", -0.2f, 1.04f, 0.7f, 0.55f, 0.03f, 0.7f));
            b.add(School.box("yellow_concrete", 0.3f, 1.05f, 0.7f, 0.08f, 0.05f, 0.55f));
            b.add(School.box("spruce_slab[type=bottom]", 0, 0.25f, -0.35f, 0.9f, 0.5f, 0.8f));
            furniture[i] = b;
            lamps[i] = bone();
            lamps[i].add(School.box("iron_chain[axis=y]", 0.65f, 1.45f, 1.05f, 0.3f, 0.9f, 0.3f));
            lamps[i].add(School.box("sea_lantern", 0.65f, 2.05f, 1.05f, 0.4f, 0.4f, 0.4f).glow(0x60FF60));
        }
        teacher = School.teacher(bone(), 1.1f, "blue_wool");
        // A slap with a rolled-up paper for whoever breaks the rules
        rolls = new Bone[4];
        for (int i = 0; i < rolls.length; i++) {
            rolls[i] = bone();
            rolls[i].add(School.box("white_concrete", 0, 0, 0, 0.5f, 2.2f, 0.5f));
            rolls[i].add(School.box("red_concrete", 0, 1.2f, 0, 0.55f, 0.25f, 0.55f));
        }
    }

    private int lights(int r) {
        return Math.min(DESKS, Math.max(2, stage.actors.size() + 1));
    }

    private int bell(int r) {
        return first + r * gap;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    @Override
    public int duration() {
        return bell(lit.length - 1) + 40;
    }

    @Override
    protected void frame(int t, Frame f) {
        float down = 6 * (1 - smooth(t / 18f));
        for (int i = 0; i < DESKS; i++) {
            f.bone(furniture[i]).at(desks[i][0], -down, desks[i][1])
                    .rotY(Math.atan2(desks[i][0], desks[i][1]));
            f.bone(lamps[i]).hide();
        }
        f.bone(teacher).at(0, -down, 12.5f).rotY(Math.atan2(stage.target.pos.x, stage.target.pos.z - 12.5f));
        for (Bone roll : rolls) f.bone(roll).hide();
        if (t == 4) f.notice("No copying! Sit (sneak) alone at a lit desk for the bell", 0xFFD84A);
        for (int r = 0; r < lit.length; r++) {
            int ring = bell(r);
            int from = r == 0 ? 2 : bell(r - 1) + 6;
            if (t >= from && t <= ring) {
                for (int i = 0; i < lights(r); i++) {
                    int d = lit[r][i];
                    float x = desks[d][0];
                    float z = desks[d][1];
                    f.bone(lamps[d]).at(x, -down, z).rotY(Math.atan2(x, z));
                    if (t % 6 == 0) f.warn(new Hit.Circle(x, z, 1.3f, 0, 2), 0x60FF60);
                }
                if (t == from && r > 0) f.sound("block.lever.click", 0, 2, 0, 4f, 1.4f);
                int left = ring - t;
                if (left <= 40 && left % 10 == 0 && left > 0) f.sound("block.note_block.hat", 0, 2, 0, 4f, 1.5f);
                if (left == 30) f.notice("Sit down, pens ready", 0xFF8040);
            }
            if (t == ring) {
                f.sound("block.bell.use", 0, 3, 0, 6f, 1f);
                for (Actor actor : stage.actors) {
                    boolean seated = false;
                    for (int i = 0; i < lights(r); i++) {
                        float[] d = desks[lit[r][i]];
                        seated |= actor.distanceXZ(d[0], d[1]) <= 1.4f;
                    }
                    boolean crowded = false;
                    for (Actor other : stage.actors) {
                        crowded |= other != actor && actor.distanceXZ(other.pos.x, other.pos.z) < 2.6f;
                    }
                    if (!seated || crowded || !actor.sneaking) {
                        caught.add(actor.id);
                        slapped.add(new float[]{actor.pos.x, actor.pos.z, t});
                        f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.35f, 0, 3));
                        f.sound("item.book.put", actor.pos.x, 1.5f, actor.pos.z, 4f, 0.6f);
                    }
                }
            }
        }
        int shown = 0;
        for (float[] slap : slapped) {
            if (t - slap[2] >= 10 || shown >= rolls.length) continue;
            float swing = 1 - smooth((t - slap[2]) / 4f);
            Frame.State roll = f.bone(rolls[shown++]);
            roll.visible = true;
            roll.at(slap[0], 2.6f + swing, slap[1]).rotZ(0.4 + swing);
        }
        if (t == bell(lit.length - 1) + 12) {
            f.notice("Papers in. Well done", 0x80FF80);
            f.sound("entity.player.levelup", 0, 1, 0, 1.5f, 1.4f);
            for (Actor actor : stage.actors) {
                if (!caught.contains(actor.id)) LessonJob.star(f, actor);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        for (int r = 0; r < lit.length; r++) {
            if (t > bell(r) + 2) continue;
            int mine = Math.max(0, stage.actors.indexOf(me)) % lights(r);
            float[] d = desks[lit[r][mine]];
            if (me.distanceXZ(d[0], d[1]) < 0.8f && t >= bell(r) - 10) {
                return new Coach(null, null, false, true, false, "Sit still");
            }
            return Coach.run(d[0], d[1], "To your own lit desk");
        }
        return Coach.NONE;
    }
}
