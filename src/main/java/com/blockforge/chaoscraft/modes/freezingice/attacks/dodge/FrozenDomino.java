package com.blockforge.chaoscraft.modes.freezingice.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.freezingice.attacks.dodge.FrostKit.*;

/**
 * Lines of giant ice dominoes build themselves toward you and topple as they come. The line bends
 * after you, but it bends slowly: cut across it, not away from it.
 */
public class FrozenDomino extends ZoneScript {
    private static final int LENGTH = 15;
    private static final float STEP = 2.3f;

    /** A domino once it has been placed: where its foot is and which way it falls. */
    private record Spot(float x, float z, float yaw) {}

    private Spot[][] spots;
    private Bone[][] bones;
    private float[][] head;
    private Bone rim;

    @Override
    protected void build() {
        int lines = Math.round(stage.option("lines"));
        spots = new Spot[lines][LENGTH];
        bones = new Bone[lines][LENGTH];
        head = new float[lines][];
        double from = stage.random.nextDouble() * Math.PI * 2;
        for (int line = 0; line < lines; line++) {
            double a = from + Math.PI * 2 * line / lines;
            head[line] = new float[]{sin(a) * 9.5f, cos(a) * 9.5f, (float) (a + Math.PI)};
            for (int i = 0; i < LENGTH; i++) {
                Bone domino = bones[line][i] = bone();
                box(domino, "packed_ice", 0, 1.3f, -0.2f, 1.8f, 2.6f, 0.4f);
                box(domino, "blue_ice", 0, 1.3f, 0.03f, 1.6f, 0.14f, 0.08f);
                int pips = 1 + (i + line) % 3;
                for (int p = 0; p < pips; p++) {
                    box(domino, "black_concrete", (p - (pips - 1) / 2f) * 0.45f, 1.95f, 0.03f, 0.26f, 0.26f, 0.06f);
                    box(domino, "black_concrete", (p - (pips - 1) / 2f) * 0.45f, 0.65f, 0.03f, 0.26f, 0.26f, 0.06f);
                }
                box(domino, "snow_block", 0, 2.66f, -0.2f, 1.9f, 0.12f, 0.5f);
            }
        }
        rim = bone();
        FrostKit.rim(rim, 9.8f);
    }

    private int gap() {
        return Math.max(5, Math.round(7 / stage.speed()));
    }

    private int falls(int line, int i) {
        return stage.warn() + line * 24 + lead() + i * gap();
    }

    @Override
    public int duration() {
        return falls(spots.length - 1, LENGTH - 1) + 26;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 9.2f);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int line = 0; line < spots.length; line++) {
            for (int i = 0; i < LENGTH; i++) {
                Spot s = spots[line][i];
                if (s == null || t < falls(line, i) || t >= falls(line, i) + 3) continue;
                hits.add(new Hit.Rect(s.x + sin(s.yaw) * 1.3f, s.z + cos(s.yaw) * 1.3f, 0.9f, 1.3f, s.yaw, 0, 2.5f));
            }
        }
        return hits;
    }

    /** Sets down the next domino of a line, leaning it toward the player. */
    private void place(int line, int i) {
        float[] h = head[line];
        float wanted = heading(stage.target.pos.x - h[0], stage.target.pos.z - h[1]);
        if (length(h[0], h[1]) > 9) wanted = heading(-h[0], -h[1]);
        float yaw = i == 0 ? wanted : wrap(h[2] + clamp(wrap(wanted - h[2]), -0.42f, 0.42f));
        spots[line][i] = new Spot(h[0], h[1], yaw);
        h[0] += sin(yaw) * STEP;
        h[1] += cos(yaw) * STEP;
        h[2] = yaw;
    }

    @Override
    protected void show(int t, Frame f) {
        f.bone(rim).at(0, -1.2f * (1 - smooth(t / 14f)), 0);
        for (int line = 0; line < spots.length; line++) {
            for (int i = 0; i < LENGTH; i++) {
                int fall = falls(line, i);
                if (t == fall - lead()) {
                    place(line, i);
                    replan();
                    f.sound("block.packed_mud.place", spots[line][i].x, 1, spots[line][i].z, 2f, 0.6f + i * 0.06f);
                }
                Spot s = spots[line][i];
                Frame.State state = f.bone(bones[line][i]);
                if (s == null || t > fall + 24) {
                    state.hide();
                    continue;
                }
                float up = smooth((t - fall + lead()) / 8f);
                float tip = smooth((t - fall + 7) / 7f);
                state.at(s.x, -2.8f * (1 - up) - 0.12f * smooth((t - fall - 14) / 8f), s.z).rotY(s.yaw)
                        .rotX(tip * tip * Math.PI / 2);
                if (t == fall) {
                    float x = s.x + sin(s.yaw) * 1.5f, z = s.z + cos(s.yaw) * 1.5f;
                    f.sound("block.stone.break", x, 0.5f, z, 3f, 0.5f);
                    f.sound("block.glass.break", x, 0.5f, z, 1.5f, 0.6f + i * 0.04f);
                    frost(f, x, 0.3f, z, 14, 1);
                    chill(f, 1, x, z, 2.5f);
                }
            }
        }
    }

    @Override
    public int immunityTicks() {
        return 15;
    }
}
