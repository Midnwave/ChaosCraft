package com.blockforge.chaoscraft.modes.doom.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

import static com.blockforge.chaoscraft.modes.doom.attacks.display.DoomParts.*;

/**
 * A vast pipe organ. The mouths that light up are about to blow fire down their lanes, so stand in
 * front of a dark pipe; on every third bar it shrieks at head height and you duck.
 */
public class HellOrgan extends DoomShow {
    private static final float Z = 11;
    private static final float WIDE = 2;

    private Bone desk;
    private Bone[] pipes, mouths;
    private int count;
    private boolean[][] quiet;

    @Override
    protected void build() {
        count = Math.round(stage.option("pipes"));
        int bars = Math.round(stage.option("bars"));
        int silent = Math.round(stage.option("silent"));
        quiet = new boolean[bars][count];
        int last = count / 2;
        for (int bar = 0; bar < bars; bar++) {
            for (int tries = 0; ; tries++) {
                int pick = stage.random.nextInt(count);
                boolean near = Math.abs(pick - last) <= 2 && pick != last;
                // The first chord never leaves you where you already stand
                if (bar == 0 && Math.abs(x(pick)) < 1.3f) continue;
                if (near || tries > 60) {
                    quiet[bar][pick] = true;
                    last = pick;
                    break;
                }
            }
            if (silent > 1) {
                // A second dark pipe right beside it, never one far off to lure you out of reach
                int beside = last + (stage.random.nextBoolean() ? 1 : -1);
                if (beside < 0 || beside >= count || bar == 0 && Math.abs(x(beside)) < 1.3f) beside = 2 * last - beside;
                if (beside >= 0 && beside < count && !(bar == 0 && Math.abs(x(beside)) < 1.3f)) quiet[bar][beside] = true;
            }
        }
        desk = bone();
        desk.add(block("stripped_dark_oak_wood[axis=x]", 0, 0.7f, Z + 0.4f, count * WIDE + 1.6f, 1.4f, 1.8f));
        desk.add(block("polished_blackstone", 0, 1.55f, Z + 0.4f, count * WIDE + 2, 0.3f, 2.1f));
        for (float x = -count + 0.5f; x < count; x += 0.5f) {
            desk.add(block(Math.round(x * 2) % 3 == 0 ? "black_concrete" : "bone_block", x, 1.75f, Z - 0.3f, 0.36f, 0.12f, 0.8f));
        }
        for (float side : new float[]{-1, 1}) {
            desk.add(block("polished_blackstone_bricks", side * (count + 0.9f), 3.5f, Z + 0.6f, 0.9f, 7, 1.2f));
            desk.add(block("soul_lantern", side * (count + 0.9f), 7.4f, Z + 0.6f, 0.7f, 0.7f, 0.7f));
        }
        pipes = new Bone[count];
        mouths = new Bone[count];
        for (int i = 0; i < count; i++) {
            float height = 4.5f + 2.6f * (float) Math.abs(Math.sin(i * 1.9 + 0.6));
            pipes[i] = bone();
            pipes[i].add(block("waxed_copper_block", x(i), 1.6f + height / 2, Z + 0.9f, 1.2f, height, 1.2f));
            pipes[i].add(block("waxed_copper_block", x(i), 1.6f + height / 2, Z + 0.9f, 1.18f, height, 1.18f).rotY(PI / 4));
            pipes[i].add(block("gold_block", x(i), 1.75f + height, Z + 0.9f, 1.55f, 0.3f, 1.55f));
            pipes[i].add(block("black_concrete", x(i), 2.3f, Z + 0.25f, 0.8f, 0.55f, 0.15f));
            mouths[i] = bone();
            mouths[i].add(block("shroomlight", x(i), 2.3f, Z + 0.15f, 0.86f, 0.6f, 0.1f).glow(0xFF5511));
            mouths[i].add(block("orange_stained_glass", x(i), 2.3f, Z - 0.25f, 0.6f, 0.45f, 0.7f));
        }
        rail(fence(0));
    }

    private float x(int i) {
        return (i - (count - 1) / 2f) * WIDE;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, count * WIDE / 2 - 0.1f, 6);
    }

    private int beat() {
        return ticks(stage.option("beat-ticks"));
    }

    private int chord(int bar) {
        return stage.warn() + 36 + bar * beat();
    }

    @Override
    public int duration() {
        return chord(quiet.length - 1) + 30;
    }

    @Override
    protected int warningColour() {
        return 0xFF8800;
    }

    @Override
    protected int lead() {
        return 34;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        for (int bar = 0; bar < quiet.length; bar++) {
            int since = t - chord(bar);
            if (since >= 0 && since < 3) {
                for (int i = 0; i < count; i++) {
                    if (!quiet[bar][i]) {
                        hits.add(new Hit.Lane(x(i), Z - 1.5f, x(i), -6.5f, Math.min(1.8f, 1.5f * stage.size()), 0, 3));
                    }
                }
            }
            // The shriek between bars
            int shriek = since - beat() / 2;
            if (bar % 3 == 1 && shriek >= 0 && shriek < 5) {
                hits.add(new Hit.Rect(0, 0, count * WIDE / 2 + 1, 8, 0, 1.5f, 3));
            }
        }
        return hits;
    }

    @Override
    protected void draw(int t, Frame f) {
        float rise = smooth(t / 22f);
        f.bone(desk).at(0, -3 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            boolean lit = false;
            float kick = 0;
            for (int bar = 0; bar < quiet.length; bar++) {
                int since = t - chord(bar);
                if (quiet[bar][i]) continue;
                if (since >= -Math.min(26, beat() - 8) && since < 4) lit = true;
                if (since >= 0 && since < 8) kick = 0.3f * (1 - since / 8f);
            }
            f.bone(pipes[i]).at(0, -10 * (1 - rise) + kick, 0);
            Frame.State mouth = f.bone(mouths[i]);
            if (!lit) mouth.hide();
            if (lit && t % 4 == 0) {
                f.particle("FLAME", x(i), 2.3f, Z - 0.5f, 3, 0.2f);
                f.dust(0xFF6600, x(i), 0.15f, Z - 3 - (t % 16), 2, 0.2f, 1.2f);
            }
        }
        if (t == 0) f.sound("block.bell.resonate", 0, 3, 8, 3f, 0.5f);
        for (int bar = 0; bar < quiet.length; bar++) {
            int since = t - chord(bar);
            if (since == 0) {
                f.sound("block.note_block.bass", 0, 2, 4, 4f, 0.6f);
                f.sound("block.note_block.didgeridoo", 0, 2, 4, 3f, 0.7f + 0.1f * (bar % 4));
                f.sound("item.firecharge.use", 0, 2, 4, 3f, 0.5f);
                for (int i = 0; i < count; i++) {
                    if (quiet[bar][i]) continue;
                    for (float z = Z - 2; z > -6; z -= 2.2f) f.particle("FLAME", x(i), 0.7f, z, 6, 0.55f);
                    f.particle("CAMPFIRE_COSY_SMOKE", x(i), 7.5f, Z + 0.9f, 2, 0.3f);
                }
            }
            if (bar % 3 == 1 && since == beat() / 2 - 24) {
                f.notice("It shrieks - duck!", 0xCC88FF);
                f.sound("entity.ghast.warn", 0, 3, 6, 2f, 0.6f);
            }
            if (bar % 3 == 1) {
                int shriek = since - beat() / 2;
                if (shriek >= -20 && shriek < 6 && t % 3 == 0) {
                    for (float x = -count; x <= count; x += 1.5f) f.dust(0xAA55FF, x, 1.75f, -shriek * 0.2f, 1, 0.2f, 1.4f);
                }
                if (shriek == 0) f.sound("entity.ghast.scream", 0, 2, 0, 3f, 0.8f);
            }
        }
    }
}
