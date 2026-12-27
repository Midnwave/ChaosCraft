package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * You are on the foundry's belt, and it is dragging you into the grinder. Walk against it and hop the
 * crates it brings down. Now and then it clanks into reverse and drags you at the other grinder.
 */
class GrinderBelt extends Dart {
    private static final float WIDE = 2.5f, END = 7.4f;
    private static final int SLATS = 14, CRATES = 6;

    private Bone bed;
    private Bone[] slats, drums, crates;
    private int[] turns;
    private int[] spawned;
    private int first;
    private float travelled;

    @Override
    protected void build() {
        int n = count("reversals");
        turns = new int[n];
        for (int k = 0; k < n; k++) turns[k] = start() + (k + 1) * active() / (n + 1);
        first = stage.random.nextBoolean() ? 1 : -1;
        List<Integer> due = new ArrayList<>();
        int every = ticks(stage.option("crate-every"), 22);
        for (int t = start() + 4; t < end() - 40; t += every) {
            int until = end();
            for (int turn : turns) {
                if (turn > t) {
                    until = turn - ticks(20, 16);
                    break;
                }
            }
            // A crate only sets off if it will be past the middle before the belt turns
            if (t + 8 / crateSpeed() < until) due.add(t);
        }
        spawned = due.stream().mapToInt(Integer::intValue).toArray();

        bed = bone();
        bed.add(block("blackstone", 0, -0.02f, 0, WIDE * 2, 0.12f, END * 2 - 1.6f));
        for (float side : new float[]{-1, 1}) {
            bed.add(block("polished_blackstone", side * (WIDE + 0.3f), 0.45f, 0, 0.4f, 0.9f, END * 2));
            for (float z = -END; z <= END; z += 2.45f) {
                bed.add(block("iron_block", side * (WIDE + 0.3f), 1, z, 0.55f, 0.25f, 0.55f));
            }
        }
        slats = new Bone[SLATS];
        for (int k = 0; k < SLATS; k++) {
            slats[k] = bone().add(block("polished_deepslate", 0, 0.08f, 0, WIDE * 2, 0.07f, 0.35f));
        }
        drums = new Bone[2];
        for (int k = 0; k < 2; k++) {
            drums[k] = bone();
            drums[k].add(block("iron_block", 0, 0, 0, WIDE * 2, 1.2f, 1.2f));
            drums[k].add(block("iron_block", 0, 0, 0, WIDE * 2 - 0.05f, 1.2f, 1.2f).rotX(PI / 4));
            for (float x = -2; x <= 2; x += 0.8f) {
                for (int s = 0; s < 4; s++) {
                    double a = s * PI / 2 + (Math.round(x * 5) % 2 == 0 ? PI / 4 : 0);
                    drums[k].add(block("netherite_block", x, cos(a) * 0.85f, sin(a) * 0.85f, 0.25f, 0.4f, 0.25f)
                            .rotX(a));
                }
            }
        }
        crates = new Bone[CRATES];
        for (int k = 0; k < CRATES; k++) {
            crates[k] = bone();
            for (float x = -1.95f; x <= 2; x += 0.98f) {
                crates[k].add(block("barrel[facing=up]", x, 0.3f, 0, 0.9f, 0.55f, 0.6f));
                crates[k].add(block("iron_block", x, 0.3f, 0, 0.94f, 0.1f, 0.64f));
            }
        }
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, WIDE, END + 0.1f);
    }

    private int start() {
        return stage.warn() + 10;
    }

    /** Each run of the belt is long enough to carry an idle rider into a grinder. */
    private int active() {
        int least = (int) Math.ceil(6.8f / pull()) + 20;
        return Math.max(Math.round(stage.option("active-ticks")), (count("reversals") + 1) * least);
    }

    private int end() {
        return start() + active();
    }

    @Override
    public int duration() {
        return end() + 20;
    }

    private float pull() {
        return Math.min(0.12f, stage.option("pull") * stage.speed());
    }

    private float crateSpeed() {
        return Math.min(0.3f, 0.19f * stage.speed());
    }

    /** Which way the belt runs on a tick: toward +z or -z, or 0 while it stands. */
    private int way(int t) {
        if (t < start() || t >= end()) return 0;
        int way = first;
        for (int turn : turns) {
            if (t >= turn) way = -way;
            else if (t >= turn - ticks(20, 16)) return 0;
        }
        return way;
    }

    private int heading(int t) {
        int way = first;
        for (int turn : turns) {
            if (t >= turn) way = -way;
        }
        return way;
    }

    private float crateZ(int k, int t) {
        return -heading(spawned[k]) * (6.4f - crateSpeed() * (t - spawned[k]));
    }

    private boolean riding(int k, int t) {
        return t >= spawned[k] && crateSpeed() * (t - spawned[k]) <= 12.8f && heading(t) == heading(spawned[k]);
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        hits.add(new Hit.Rect(0, END, WIDE + 0.3f, 0.9f, 0, 0, 3));
        hits.add(new Hit.Rect(0, -END, WIDE + 0.3f, 0.9f, 0, 0, 3));
        for (int k = 0; k < spawned.length; k++) {
            if (riding(k, t)) {
                float z = crateZ(k, t);
                hits.add(new Hit.Lane(-WIDE, z, WIDE, z, 0.55f * stage.size(), 0, LOW));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = -3 * (1 - smooth(t / 18f));
        f.bone(bed).at(0, rise, 0);
        int way = way(t);
        travelled += way * pull();
        for (int k = 0; k < SLATS; k++) {
            float z = ((k * 13f / SLATS + travelled) % 13 + 13) % 13 - 6.5f;
            f.bone(slats[k]).at(0, rise, z);
        }
        for (int k = 0; k < 2; k++) {
            float z = k == 0 ? END : -END;
            // Both turn inward, the one you are dragged at twice as hard
            float spin = t * (way == (k == 0 ? 1 : -1) ? 0.5f : 0.15f) * (k == 0 ? -1 : 1);
            f.bone(drums[k]).at(0, 0.95f + rise, z).rotX(spin);
            if (t % 5 == 0) f.particle("CRIT", 0, 0.8f, z - Math.signum(z) * 0.8f, 8, 1.2f);
        }
        if (way != 0) f.push(0, 0, 12, 0, 0, way * pull());
        for (Bone crate : crates) f.bone(crate).hide();
        for (int k = 0; k < spawned.length; k++) {
            if (!riding(k, t)) continue;
            Frame.State s = f.bone(crates[k % CRATES]);
            s.visible = true;
            s.at(0, 0, crateZ(k, t));
            if (t == spawned[k]) f.sound("block.barrel.close", 0, 1, crateZ(k, t), 3f, 0.6f);
        }
        if (way != 0 && t % 8 == 0) f.sound("block.grindstone.use", 0, 1, way * END, 2f, 0.6f);
        for (int turn : turns) {
            if (t == turn - ticks(20, 16)) {
                f.sound("block.anvil.destroy", 0, 1, 0, 3f, 0.6f);
                f.notice("The belt is reversing!", 0xFFAA22);
            }
        }
        if (t == start() - 10) f.notice("Walk against the belt!", 0xFFAA22);
        if (t == 0) f.sound("block.piston.extend", 0, 1, 0, 3f, 0.5f);
    }

    @Override
    public Coach coach(int t, Actor me) {
        int way = way(t + 2);
        Coach hold = Coach.run(0, way * -1.5f, "Walk against the belt");
        return DoomParts.weave(t, me, hold, this::at, fence(t), 0, way * pull());
    }
}
