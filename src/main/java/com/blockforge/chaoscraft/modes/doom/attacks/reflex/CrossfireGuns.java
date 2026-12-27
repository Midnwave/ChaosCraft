package com.blockforge.chaoscraft.modes.doom.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * Four hell-guns ring you and fire straight across where you stand, first as a plus, then as a cross.
 * Step into the free quarter each time, and do not be sure the pattern will change.
 */
class CrossfireGuns extends Dart {
    private static final float OUT = 8, ARM = 9;

    private Bone[] guns, rods, beams;
    private int[] begin;
    private boolean[] diagonal, known;
    private float[][] at;
    private float base;

    @Override
    protected void build() {
        int n = count("volleys");
        begin = new int[n];
        diagonal = new boolean[n];
        known = new boolean[n];
        at = new float[n][];
        base = stage.random.nextFloat() * TAU;
        int t = stage.warn() + 8;
        for (int i = 0; i < n; i++) {
            begin[i] = t;
            diagonal[i] = i == 0 ? stage.random.nextBoolean()
                    : stage.random.nextFloat() < 0.75f ? !diagonal[i - 1] : diagonal[i - 1];
            t = fires(i) + ticks(lerp(24, 10, i / Math.max(1f, n - 1)), 8);
        }
        guns = new Bone[4];
        for (int k = 0; k < 4; k++) {
            guns[k] = bone();
            guns[k].add(block("polished_blackstone", 0, 0.45f, 0, 1.5f, 0.9f, 1.5f));
            guns[k].add(block("black_concrete", 0, 1.3f, -0.4f, 0.8f, 0.8f, 2));
            guns[k].add(block("iron_block", 0, 1.3f, -1.4f, 1, 1, 0.25f));
            guns[k].add(block("iron_block", 0, 1.3f, 0.35f, 1.05f, 1.05f, 0.3f));
            guns[k].add(block("shroomlight", 0, 1.3f, -1.55f, 0.5f, 0.5f, 0.1f).glow(0xFF5500));
            guns[k].add(block("bone_block", 0, 2.05f, -0.2f, 0.55f, 0.5f, 0.55f));
        }
        rods = new Bone[2];
        beams = new Bone[2];
        for (int k = 0; k < 2; k++) {
            rods[k] = bone().add(block("red_stained_glass", 0, 0.1f, 0, 0.14f, 0.08f, ARM * 2));
            beams[k] = bone();
            beams[k].add(block("shroomlight", 0, 1.2f, 0, 0.4f, 0.4f, ARM * 2));
            beams[k].add(block("orange_stained_glass", 0, 1.2f, 0, 0.9f, 0.9f, ARM * 2));
        }
        rail(fence(0));
    }

    private int aimTicks() {
        return ticks(stage.option("lock-ticks"), 12);
    }

    private int fires(int i) {
        return begin[i] + aimTicks();
    }

    private float turn(int i) {
        return base + (diagonal[i] ? PI / 4 : 0);
    }

    @Override
    public int duration() {
        return fires(begin.length - 1) + 24;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int i = 0; i < begin.length; i++) {
            if (!known[i] || t < fires(i) || t >= fires(i) + BITE) continue;
            for (int k = 0; k < 2; k++) {
                hits.add(along(at[i][0], at[i][1], turn(i) + k * PI / 2, -ARM, ARM, stage.size(), 0, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 18f);
        float x = 0, z = 0;
        float facing = base;
        Frame.State[] glass = {f.bone(rods[0]).hide(), f.bone(rods[1]).hide()};
        Frame.State[] fire = {f.bone(beams[0]).hide(), f.bone(beams[1]).hide()};
        for (int i = 0; i < begin.length; i++) {
            if (t == begin[i]) {
                at[i] = headed(8, aimTicks() * 0.7f);
                known[i] = true;
                replan();
                f.sound("block.iron_trapdoor.open", at[i][0], 1, at[i][1], 3f, diagonal[i] ? 1.4f : 0.7f);
            }
            if (!known[i] || t < begin[i]) continue;
            x = at[i][0];
            z = at[i][1];
            float from = i == 0 ? base : turn(i - 1);
            facing = lerp(from, turn(i), smooth((t - begin[i]) / 8f));
            if (t > fires(i) + 6) continue;
            for (int k = 0; k < 2; k++) {
                double a = turn(i) + k * PI / 2;
                if (t < fires(i)) {
                    glass[k].visible = true;
                    glass[k].at(x, 0, z).rotY(a);
                    if (t % 3 == 0) {
                        for (float d = -7; d <= 7; d += 1.75f) f.dust(0xFF4422, x + sin(a) * d, 0.2f, z + cos(a) * d, 1, 0, 1);
                    }
                } else {
                    fire[k].visible = t < fires(i) + 5;
                    fire[k].at(x, 0, z).rotY(a);
                }
                if (t == fires(i)) {
                    for (float d = -ARM; d <= ARM; d += 1.2f) f.particle("FLAME", x + sin(a) * d, 1.2f, z + cos(a) * d, 5, 0.3f);
                }
            }
            if (t == fires(i)) {
                f.sound("entity.generic.explode", x, 1, z, 2f, 1.3f);
                f.sound("item.firecharge.use", x, 1, z, 3f, 0.6f);
            }
        }
        // The guns sit at the four ends of the next volley and face inward
        for (int k = 0; k < 4; k++) {
            double a = facing + k * PI / 2;
            f.bone(guns[k]).at(x + sin(a) * OUT, -3 * (1 - rise), z + cos(a) * OUT).rotY(a);
        }
        if (t == 0) f.sound("block.piston.extend", 0, 1, 0, 3f, 0.5f);
    }
}
