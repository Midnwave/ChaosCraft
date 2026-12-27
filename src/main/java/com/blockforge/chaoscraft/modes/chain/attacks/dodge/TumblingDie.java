package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** A giant hollow die with one open face tumbles down a lane. Stand where the open face lands. */
public class TumblingDie extends DodgeScript {
    private static final int ROLL = 14;
    private static final int PAUSE = 3;
    private static final int ROLLS = 9;

    private Bone die, lane, mark;
    private float side, start;

    @Override
    protected void build() {
        side = 4.2f * stage.size();
        // Cell 4 is the player's; cell 5, one step on, is where the open face comes down
        start = -4 * side - side / 2;
        float h = side / 2;
        die = bone();
        face(new Vector3f(0, h, 0), new Vector3f(side, 0.3f, side));
        face(new Vector3f(0, -h, 0), new Vector3f(side, 0.3f, side));
        face(new Vector3f(0, 0, -h), new Vector3f(side, side, 0.3f));
        face(new Vector3f(h, 0, 0), new Vector3f(0.3f, side, side));
        face(new Vector3f(-h, 0, 0), new Vector3f(0.3f, side, side));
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
        pips(new Vector3f(0, 1, 0), new float[][]{{-1, -1}, {0, 0}, {1, 1}});
        pips(new Vector3f(0, -1, 0), new float[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}});
        pips(new Vector3f(1, 0, 0), new float[][]{{-1, -1}, {1, 1}});
        pips(new Vector3f(-1, 0, 0), new float[][]{{-1, -1}, {-1, 1}, {1, -1}, {1, 1}, {0, 0}});
        pips(new Vector3f(0, 0, -1), new float[][]{{0, 0}});

        lane = bone();
        for (float s : new float[]{-h - 0.2f, h + 0.2f}) {
            lane.add(Part.box("orange_stained_glass", s, 0.04f, start + side * (ROLLS + 1) / 2f, 0.22f, 0.06f,
                    side * (ROLLS + 1)).ghost());
        }
        mark = bone();
        mark.add(Part.box("lime_stained_glass", 0, 0.05f, side, side - 0.8f, 0.07f, side - 0.8f).glow(0x55FF55).ghost());
    }

    private void face(Vector3f at, Vector3f size) {
        die.add(Part.box("smooth_quartz", at.x, at.y, at.z, size.x, size.y, size.z));
    }

    private void pips(Vector3f normal, float[][] spots) {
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

    private int rollTicks() {
        return Math.max(8, Math.round(ROLL / stage.speed()));
    }

    @Override
    public float entry() {
        return (float) Math.PI;
    }

    @Override
    public int duration() {
        return stage.warn() + ROLLS * (rollTicks() + PAUSE) + 10;
    }

    @Override
    protected void frame(int t, Frame f) {
        f.bone(lane);
        int warn = stage.warn();
        int each = rollTicks() + PAUSE;
        int since = Math.max(0, t - warn);
        int roll = since / each;
        float u = roll >= ROLLS ? 0 : clamp01((since % each) / (float) rollTicks());
        roll = Math.min(roll, ROLLS);

        float back = start + roll * side;
        Vector3f edge = new Vector3f(0, 0, back + side);
        float tip = u * u * 1.5708f;
        Vector3f centre = new Vector3f(0, side / 2, back + side / 2).sub(edge);
        new Quaternionf().rotateX(tip).transform(centre).add(edge);

        Frame.State state = f.bone(die).at(centre.x, centre.y, centre.z).rotX(roll * 1.5707963 + tip);
        if (t >= warn && u > 0) state.danger();
        f.bone(mark).scale(roll < 5 ? 1f : 0);

        if (t >= warn && roll < ROLLS && since % each == rollTicks()) {
            f.sound("item.mace.smash_ground", 0, 0, back + side * 1.5f, 3f, 0.8f);
            f.particle("CAMPFIRE_COSY_SMOKE", 0, 0.2f, back + side * 1.5f, 24, side / 2);
        }
        if (t == 0) f.sound("block.bone_block.fall", 0, 2, start + side / 2, 3f, 0.5f);
        if (t % 8 == 0 && roll < 5) f.dust(0x55FF55, 0, 0.3f, side, 10, 1.2f, 1.4f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        return Coach.go(0, side, "Stand on the green square: the open face lands there");
    }
}
