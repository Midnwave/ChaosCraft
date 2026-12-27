package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * Towers copy themselves block on block around you, lean, and crash down where you are. First one at a
 * time, then in crossing pairs, then in fans of three with only a wedge to stand in.
 */
public class StackOverflow extends Planned {
    private static final int TOWERS = 6;
    private static final int CUBES = 6;
    private static final float CUBE = 1.5f;
    private static final float AWAY = 7;

    private record Fall(int tower, int lean, int crash, float heading) {}

    private final Bone[] towers = new Bone[TOWERS];
    private final float[][] bases = new float[TOWERS][2];
    private final List<Fall> falls = new ArrayList<>();
    private final List<int[]> order = new ArrayList<>();
    private float width;
    private int gap;

    @Override
    protected void build() {
        width = 2.3f * stage.size();
        gap = Math.max(14, ticks(22));
        for (int i = 0; i < TOWERS; i++) {
            double a = 2 * Math.PI * i / TOWERS + 0.4;
            bases[i][0] = sin(a) * AWAY;
            bases[i][1] = cos(a) * AWAY;
            Bone b = bone();
            for (int k = 0; k < CUBES; k++) {
                float y = CUBE * k + CUBE / 2;
                if (k % 2 == 0) {
                    Glitch.missing(b, 0, y, 0, CUBE - 0.1f);
                } else {
                    b.add(Glitch.box("purpur_pillar", 0, y, 0, CUBE - 0.25f, CUBE, CUBE - 0.25f).rotY(k * 0.3));
                    b.add(Glitch.box("crying_obsidian", 0, y, 0, CUBE - 0.05f, 0.3f, CUBE - 0.05f).rotY(k * 0.3));
                }
            }
            towers[i] = b;
        }
        int singles = Math.round(stage.option("singles"));
        int pairs = Math.round(stage.option("pairs"));
        int fans = Math.round(stage.option("fans"));
        for (int i = 0; i < singles; i++) order.add(new int[]{1});
        for (int i = 0; i < pairs; i++) order.add(new int[]{2});
        for (int i = 0; i < fans; i++) order.add(new int[]{3});
        yard(Fence.circle(0, 0, 9));
    }

    private int warning() {
        return Math.max(stage.warn(), 24);
    }

    private int leanAt(int n) {
        return 8 + n * (warning() + gap);
    }

    @Override
    public int duration() {
        return leanAt(order.size() - 1) + warning() + 30;
    }

    private void topple(int t, int count) {
        float px = stage.target.pos.x, pz = stage.target.pos.z;
        int first = stage.random.nextInt(TOWERS);
        for (int k = 0; k < count; k++) {
            int tower = (first + k * 2) % TOWERS;
            float aim = (float) Math.atan2(px - bases[tower][0], pz - bases[tower][1]);
            // In a fan the outer two miss to either side
            if (count == 3 && k > 0) aim += (k == 1 ? 1 : -1) * 0.42f;
            falls.add(new Fall(tower, t, t + warning(), aim));
            float length = CUBE * CUBES;
            plan(t + warning(), 3, new Hit.Lane(bases[tower][0], bases[tower][1],
                    bases[tower][0] + sin(aim) * length, bases[tower][1] + cos(aim) * length, width, 0, 2.6f));
        }
    }

    @Override
    protected void paint(int t, Frame f) {
        for (int n = 0; n < order.size(); n++) {
            if (t == leanAt(n)) topple(t, order.get(n)[0]);
        }
        for (int i = 0; i < TOWERS; i++) {
            Fall fall = null;
            for (Fall each : falls) {
                if (each.tower == i && t >= each.lean && t < each.crash + 12) fall = each;
            }
            float built = smooth(t / 30f);
            Frame.State state = Glitch.pose(f, towers[i]).at(bases[i][0], -CUBE * CUBES * (1 - built), bases[i][1]);
            if (fall == null) {
                state.rotY(sin(t * 0.05 + i) * 0.2);
                continue;
            }
            float p = (t - fall.lean) / (float) (fall.crash - fall.lean);
            float tilt = p < 0.75f ? 0.22f * smooth(p / 0.75f) + 0.03f * sin(t * 1.7)
                    : lerp(0.22f, (float) Math.PI / 2 - 0.06f, smooth((p - 0.75f) * 4));
            state.at(bases[i][0], 0.4f * smooth(p * 3), bases[i][1]).rotY(fall.heading).rotX(tilt);
            if (t == fall.lean) f.sound("block.deepslate_tiles.break", bases[i][0], 3, bases[i][1], 2.5f, 0.5f);
            if (t == fall.crash) {
                for (int k = 2; k <= 5; k++) {
                    float x = bases[i][0] + sin(fall.heading) * CUBE * k;
                    float z = bases[i][1] + cos(fall.heading) * CUBE * k;
                    f.particle("LARGE_SMOKE", x, 0.3f, z, 6, 0.6f);
                    f.particle("REVERSE_PORTAL", x, 0.5f, z, 10, 0.7f);
                }
                f.sound("block.anvil.land", stage.target.pos.x, 0, stage.target.pos.z, 1.5f, 0.5f);
                f.sound("entity.generic.explode", bases[i][0], 0, bases[i][1], 1.5f, 0.7f);
            }
        }
        if (t == 2) f.sound("block.note_block.bit", 0, 3, 0, 2f, 0.5f);
    }
}
