package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Giant hollow dice with one open face tumble down a chained-off lane, one after another. Stand where
 * the open face is going to come down: watch it turn, because the mark only shows at the last moment.
 */
public class TumblingDie extends DodgeScript {
    private static final int ROLL = 14;
    private static final int PAUSE = 3;
    private static final int ROLLS = 9;
    /** Rolls between one die setting off and the next. */
    private static final int APART = 5;

    private Bone[] dice, marks;
    /** Where each die's open face comes down, in squares from where you stood. */
    private int[] cell;
    private int[] phase;
    private int[] starts;
    private Bone lane;
    private float side, start;

    @Override
    protected void build() {
        side = 4.2f * stage.size();
        // Square 4 of a die's path is where you stood
        start = -4 * side - side / 2;
        int count = Math.round(stage.option("dice"));
        dice = new Bone[count];
        marks = new Bone[count];
        cell = new int[count];
        phase = new int[count];
        starts = new int[count];
        for (int i = 0; i < count; i++) {
            int last = i == 0 ? 0 : cell[i - 1];
            do cell[i] = stage.random.nextInt(3) - 1;
            while (cell[i] == last);
            phase[i] = Math.floorMod(1 - (4 + cell[i]), 4);
            starts[i] = i == 0 ? stage.warn() : Math.max(starts[i - 1] + APART * each(), lateEnough(i));
            dice[i] = die();
            marks[i] = bone().add(Part.box("lime_stained_glass", 0, 0.05f, cell[i] * side, side - 0.8f, 0.07f,
                    side - 0.8f).glow(0x55FF55).ghost());
        }
        lane = bone();
        for (float s : new float[]{-side / 2 - 0.2f, side / 2 + 0.2f}) {
            lane.add(Part.box("orange_stained_glass", s, 0.04f, start + side * (ROLLS + 1) / 2f, 0.22f, 0.06f,
                    side * (ROLLS + 1)).ghost());
        }
        rail(fence(0));
    }

    private Bone die() {
        float h = side / 2;
        Bone die = bone();
        face(die, new Vector3f(0, h, 0), new Vector3f(side, 0.3f, side));
        face(die, new Vector3f(0, -h, 0), new Vector3f(side, 0.3f, side));
        face(die, new Vector3f(0, 0, -h), new Vector3f(side, side, 0.3f));
        face(die, new Vector3f(h, 0, 0), new Vector3f(0.3f, side, side));
        face(die, new Vector3f(-h, 0, 0), new Vector3f(0.3f, side, side));
        // The open front face: a rim only
        for (float s : new float[]{-1, 1}) {
            die.add(Part.box("lime_concrete", 0, s * (h - 0.2f), h, side, 0.4f, 0.35f).glow(0x55FF55));
            die.add(Part.box("lime_concrete", s * (h - 0.2f), 0, h, 0.4f, side, 0.35f).glow(0x55FF55));
        }
        for (float a : new float[]{-h, h}) {
            for (float b : new float[]{-h, h}) {
                die.add(Part.box("netherite_block", 0, a, b, side + 0.2f, 0.36f, 0.36f).ghost());
                die.add(Part.box("netherite_block", a, 0, b, 0.36f, side + 0.2f, 0.36f).ghost());
                die.add(Part.box("netherite_block", a, b, 0, 0.36f, 0.36f, side + 0.2f).ghost());
            }
        }
        pips(die, new Vector3f(0, 1, 0), new float[][]{{-1, -1}, {0, 0}, {1, 1}});
        pips(die, new Vector3f(0, -1, 0), new float[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}});
        pips(die, new Vector3f(1, 0, 0), new float[][]{{-1, -1}, {1, 1}});
        pips(die, new Vector3f(-1, 0, 0), new float[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}, {0, 0}});
        pips(die, new Vector3f(0, 0, -1), new float[][]{{0, 0}});
        return die;
    }

    private void face(Bone die, Vector3f at, Vector3f size) {
        die.add(Part.box("smooth_quartz", at.x, at.y, at.z, size.x, size.y, size.z));
    }

    private void pips(Bone die, Vector3f normal, float[][] spots) {
        float h = side / 2;
        float spread = side * 0.26f;
        for (float[] spot : spots) {
            Vector3f at = new Vector3f(normal).mul(h + 0.12f);
            Vector3f size = new Vector3f(0.6f, 0.6f, 0.6f);
            if (normal.x != 0) {
                at.add(0, spot[0] * spread, spot[1] * spread);
                size.x = 0.12f;
            } else if (normal.y != 0) {
                at.add(spot[0] * spread, 0, spot[1] * spread);
                size.y = 0.12f;
            } else {
                at.add(spot[0] * spread, spot[1] * spread, 0);
                size.z = 0.12f;
            }
            die.add(Part.box("black_concrete", at.x, at.y, at.z, size.x, size.y, size.z).ghost());
        }
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, side / 2 - 0.15f, side * 1.45f);
    }

    private int rollTicks() {
        return Math.max(8, Math.round(ROLL / stage.speed()));
    }

    private int each() {
        return rollTicks() + PAUSE;
    }

    private int startOf(int die) {
        return starts[die];
    }

    /** Rolls after which the die before this one is out of the way. */
    private int clearOf(int die) {
        return Math.max(4 + cell[die - 1] + 1, 4 + cell[die] + 2);
    }

    /** The soonest a die may set off and still leave time to walk from the last open face to its own. */
    private int lateEnough(int die) {
        int free = starts[die - 1] + clearOf(die) * each();
        int walk = (int) Math.ceil(Math.abs(cell[die] - cell[die - 1]) * side / Sim.WALK) + 12;
        return free + walk - (4 + cell[die]) * each();
    }

    private int rollAt(int die, int t) {
        return Math.min(ROLLS, Math.max(0, t - startOf(die)) / each());
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public int duration() {
        return startOf(dice.length - 1) + ROLLS * each() + 10;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(lane);
        for (int i = 0; i < dice.length; i++) {
            int since = Math.max(0, t - startOf(i));
            int roll = rollAt(i, t);
            float u = roll >= ROLLS ? 0 : clamp01((since % each()) / (float) rollTicks());
            float back = start + roll * side;
            Vector3f edge = new Vector3f(0, 0, back + side);
            float tip = u * u * 1.5708f;
            Vector3f centre = new Vector3f(0, side / 2, back + side / 2).sub(edge);
            new Quaternionf().rotateX(tip).transform(centre).add(edge);

            Frame.State state = f.bone(dice[i]).at(centre.x, centre.y, centre.z)
                    .rotX((roll + phase[i]) * 1.5707963 + tip);
            boolean shown = t >= (i == 0 ? 0 : startOf(i) - each()) && roll < ROLLS;
            if (!shown) state.hide();
            else if (t >= startOf(i) && u > 0) state.danger();

            int lands = 4 + cell[i];
            // The first one shows its mark from the start; after that you have to read the die
            boolean marked = shown && roll < lands && (i == 0 || roll >= lands - 1);
            f.bone(marks[i]).scale(marked ? 1f : 0);
            if (marked && t % 8 == 0) f.dust(0x55FF55, 0, 0.3f, cell[i] * side, 10, 1.2f, 1.4f);
            if (shown && t >= startOf(i) && since % each() == rollTicks()) {
                f.sound("item.mace.smash_ground", 0, 0, back + side * 1.5f, 3f, roll + 1 == lands ? 1.3f : 0.8f);
                f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.2f, back + side * 1.5f, 24, side / 2);
            }
            if (t == (i == 0 ? 0 : startOf(i) - each())) {
                f.sound("block.bone_block.fall", 0, 2, start + side / 2, 3f, 0.5f);
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Stay put until the die you are inside has rolled off, then make for the next one's square
        int current = 0;
        while (current < dice.length - 1) {
            if (rollAt(current, t) < clearOf(current + 1)) break;
            current++;
        }
        return Coach.run(0, cell[current] * side, "Stand where the open face is going to land");
    }
}
