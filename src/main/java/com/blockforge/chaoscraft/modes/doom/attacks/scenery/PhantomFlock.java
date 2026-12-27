package com.blockforge.chaoscraft.modes.doom.attacks.scenery;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomShow;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Burning phantoms strafe the arena in flights. Jump the ones that skim the floor (white smoke) and
 * duck the ones that come in at your head (purple).
 */
public class PhantomFlock extends DoomShow {
    private static final float RUN = 13;

    private Bone roost;
    private boolean[][] low;
    private float[][][] lines;
    private int flock;

    @Override
    protected void build() {
        flock = Math.round(stage.option("flock"));
        int waves = Math.round(stage.option("waves"));
        low = new boolean[waves][flock];
        lines = new float[waves][][];
        for (int w = 0; w < waves; w++) {
            for (int i = 0; i < flock; i++) {
                low[w][i] = i > 0 && stage.random.nextFloat() < 0.65f ? !low[w][i - 1] : stage.random.nextBoolean();
            }
        }
        roost = bone();
        for (int i = 0; i < 6; i++) {
            double a = TAU * i / 6;
            float x = sin(a) * 13, z = cos(a) * 13;
            roost.add(block("polished_basalt", x, 3, z, 0.9f, 6, 0.9f));
            roost.add(block("blackstone", x, 6.2f, z, 1.6f, 0.4f, 1.6f));
            roost.add(block("skeleton_skull", x, 6.8f, z, 0.8f, 0.8f, 0.8f).rotY(a + PI));
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 11);
    }

    private float speed() {
        return stage.option("swoop-speed") * stage.speed();
    }

    /** Ticks between phantoms: never so few that you cannot land from one before the next. */
    private int gap() {
        return Math.max(14, ticks(stage.option("gap")));
    }

    private int approach() {
        return (int) Math.ceil(RUN / speed());
    }

    private int lock(int w) {
        return stage.warn() + w * (approach() + flock * gap() + ticks(22));
    }

    /** The tick phantom i of wave w passes the marked spot. */
    private int pass(int w, int i) {
        return lock(w) + approach() + 14 + i * gap();
    }

    @Override
    public int duration() {
        return pass(low.length - 1, flock - 1) + approach() + 14;
    }

    /** {x, z, heading} of phantom i of wave w, or null when it is out of the arena. */
    private float[] flying(int w, int i, int t) {
        if (lines[w] == null) return null;
        float[] line = lines[w][i];
        float along = (t - pass(w, i)) * speed();
        if (along < -RUN || along > RUN) return null;
        return new float[]{line[0] + sin(line[2]) * along, line[1] + cos(line[2]) * along, line[2]};
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int w = 0; w < low.length; w++) {
            for (int i = 0; i < flock; i++) {
                float[] at = flying(w, i, t);
                if (at == null) continue;
                float cx = cos(at[2]) * 1.7f * stage.size(), cz = -sin(at[2]) * 1.7f * stage.size();
                hits.add(new Hit.Lane(at[0] - cx, at[1] - cz, at[0] + cx, at[1] + cz, 0.45f,
                        low[w][i] ? 0 : 1.55f, low[w][i] ? 0.7f : 2.7f));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        f.bone(roost).at(0, -8 * (1 - smooth(t / 24f)), 0);
        for (int w = 0; w < low.length; w++) {
            if (t == lock(w)) {
                lines[w] = new float[flock][];
                float a = stage.random.nextFloat() * TAU;
                float x = stage.target.pos.x, z = stage.target.pos.z;
                for (int i = 0; i < flock; i++) {
                    lines[w][i] = new float[]{x, z, a + i * 0.5f + (i % 2) * PI};
                }
                replan();
                f.sound("entity.phantom.ambient", 0, 6, 0, 4f, 0.6f);
                for (int i = 0; i < flock; i++) f.sound("block.note_block.flute", x, 1, z, 1f, low[w][i] ? 1.6f : 0.7f);
            }
            if (lines[w] == null) continue;
            for (int i = 0; i < flock; i++) {
                float[] line = lines[w][i];
                int since = t - lock(w);
                if (since >= 0 && t < pass(w, i) && t % 4 == 0) {
                    for (float d = -9; d <= 9; d += 1.8f) {
                        f.dust(low[w][i] ? 0xFFFFFF : 0xAA44FF, line[0] + sin(line[2]) * d, low[w][i] ? 0.25f : 1.9f,
                                line[1] + cos(line[2]) * d, 1, 0, i == next(w, t) ? 1.3f : 0.7f);
                    }
                }
                float[] at = flying(w, i, t);
                if (at == null) continue;
                float y = low[w][i] ? 0.3f : 1.8f;
                f.prop("p" + ((w * flock + i) % 12), "mob:phantom", at[0], y, at[1], at[2], 1.9f);
                if (t % 2 == 0) {
                    f.particle(low[w][i] ? "CLOUD" : "WITCH", at[0], y, at[1], 4, 0.5f);
                    f.particle("SOUL_FIRE_FLAME", at[0] - sin(at[2]) * 1.2f, y, at[1] - cos(at[2]) * 1.2f, 3, 0.3f);
                }
                if (t == pass(w, i) - 10) f.sound("entity.phantom.swoop", at[0], 1, at[1], 3f, low[w][i] ? 1.3f : 0.6f);
            }
        }
        for (int i = 0; i < 5; i++) {
            double a = t * 0.045 + TAU * i / 5;
            f.prop("circling" + i, "mob:phantom", sin(a) * 12, 9 + sin(t * 0.08 + i) * 0.8f, cos(a) * 12,
                    (float) a + PI / 2, 1.2f);
        }
        if (t % 4 == 0) f.particle("ASH", 0, 4, 0, 30, 8);
        if (t == 2) f.notice("White: jump.  Purple: duck.", 0xCC99FF);
    }

    /** Which phantom of the wave is due next. */
    private int next(int w, int t) {
        for (int i = 0; i < flock; i++) if (t < pass(w, i)) return i;
        return flock - 1;
    }
}
