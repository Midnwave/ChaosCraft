package com.blockforge.chaoscraft.modes.chain.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.ArrayList;
import java.util.List;

/**
 * The great bell of the gallows calls out. Green: the floor punishes anyone who stands about, while
 * cages swing at head height. Red: the slightest movement is punished. Obey each call.
 */
public class RestlessGallows extends ZoneScript {
    private static final float[] RAILS = {-3.6f, 0, 3.6f};
    private static final float REACH = 12;

    private final List<int[]> moves = new ArrayList<>(), freezes = new ArrayList<>(); // from, to
    private final Bone[] cages = new Bone[3], ropes = new Bone[3], frames = new Bone[3];
    private final float[] phase = new float[3];
    private Bone bell, green, red;
    private int end;

    @Override
    protected void build() {
        int settle = Math.max(16, Math.round(20 / stage.speed()));
        int at = stage.warn();
        for (int i = 0; i < Math.round(stage.option("calls")); i++) {
            int move = 44 + stage.random.nextInt(30);
            moves.add(new int[]{at, at + move});
            at += move + settle;
            int freeze = 24 + stage.random.nextInt(18);
            freezes.add(new int[]{at, at + freeze});
            at += freeze + 12;
        }
        end = at + 4;
        for (int i = 0; i < 3; i++) {
            phase[i] = stage.random.nextFloat() * 6.283f;
            frames[i] = bone();
            for (int s = -1; s <= 1; s += 2) {
                IronWorks.box(frames[i], "dark_oak_log", s * 8.8f, 3.6f, 0, 0.55f, 7.2f, 0.55f);
                IronWorks.beam(frames[i], "dark_oak_log", s * 8.8f, 5.6f, 0, s * 7.2f, 7.2f, 0, 0.3f);
            }
            IronWorks.box(frames[i], "dark_oak_log[axis=x]", 0, 7.3f, 0, 18.4f, 0.5f, 0.5f);
            cages[i] = bone();
            IronWorks.cage(cages[i], 0.9f, 1.3f, 8);
            IronWorks.box(cages[i], "skeleton_skull", 0, 0.45f, 0, 0.8f, 0.8f, 0.8f);
            ropes[i] = bone();
            for (int k = 0; k < 6; k++) {
                IronWorks.box(ropes[i], "iron_chain", 0, -(k + 0.5f) / 6, 0, 0.45f, 0.17f, 0.45f);
            }
        }
        bell = bone();
        IronWorks.box(bell, "gold_block", 0, -0.9f, 0, 1.4f, 1.4f, 1.4f);
        IronWorks.box(bell, "gold_block", 0, -1.75f, 0, 2.0f, 0.4f, 2.0f);
        IronWorks.box(bell, "gold_block", 0, -0.1f, 0, 0.8f, 0.4f, 0.8f);
        IronWorks.box(bell, "netherite_block", 0, -2.2f, 0, 0.35f, 0.6f, 0.35f);
        IronWorks.box(bell, "iron_chain", 0, 0.5f, 0, 0.6f, 1.0f, 0.6f);
        green = bone();
        IronWorks.lantern(green, "verdant_froglight", 0x40FF60, 0, 1.3f);
        IronWorks.ring(green, "lime_concrete", 1.3f, 12, 0.2f, 0.3f, -0.9f);
        red = bone();
        IronWorks.lantern(red, "redstone_block", 0xFF2020, 0, 1.3f);
        IronWorks.ring(red, "red_concrete", 1.3f, 12, 0.2f, 0.3f, -0.9f);
        rail(fence(0));
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(0, 0, 7.5f);
    }

    @Override
    public int duration() {
        return end;
    }

    /** How many ticks of swinging there have been: the cages hang frozen between calls to move. */
    private int swung(int t) {
        int total = 0;
        for (int[] move : moves) total += Math.max(0, Math.min(t, move[1]) - move[0]);
        return total;
    }

    private float cageX(int i, int t) {
        return 6 * sin(phase[i] + swung(t) * stage.option("cage-speed") * stage.speed() * (i == 1 ? -1 : 1));
    }

    private static boolean within(List<int[]> spans, int t) {
        for (int[] span : spans) {
            if (t >= span[0] && t < span[1]) return true;
        }
        return false;
    }

    @Override
    protected List<Hit> danger(int t) {
        List<Hit> hits = new ArrayList<>();
        if (within(moves, t)) {
            hits.add(new Hit.Idle(0, 0, REACH));
            for (int i = 0; i < 3; i++) hits.add(new Hit.Circle(cageX(i, t), RAILS[i], 1.0f * stage.size(), 1.55f, 2.9f));
        }
        if (within(freezes, t)) hits.add(new Hit.Motion(0, 0, REACH));
        return hits;
    }

    @Override
    protected void show(int t, Frame f) {
        float rise = smooth(t / (stage.warn() * 0.7f));
        for (int i = 0; i < 3; i++) {
            f.bone(frames[i]).at(0, -8 * (1 - rise), RAILS[i]);
            float x = cageX(i, t);
            float y = 1.55f + x * x * 0.02f - 8 * (1 - rise);
            float length = 7.1f - (y + 1.7f);
            f.bone(cages[i]).at(x, y, RAILS[i]).rotZ(x * 0.03);
            double lean = Math.atan2(x, 7.1f - y - 1.7f);
            f.bone(ropes[i]).at(0, 7.1f - 8 * (1 - rise), RAILS[i]).rotZ(lean)
                    .scale(1, (float) Math.hypot(x, length), 1);
        }
        boolean moving = within(moves, t);
        boolean frozen = within(freezes, t);
        double swing = 0;
        for (int[] span : moves) {
            if (t >= span[0] && t < span[0] + 30) swing = 0.6 * sin((t - span[0]) * 0.5) * (1 - (t - span[0]) / 30f);
            if (t == span[0]) {
                f.sound("block.bell.use", 0, 5, 0, 4f, 1.2f);
                f.sound("block.note_block.pling", 0, 3, 0, 3f, 1.4f);
                f.notice("MOVE! Keep your feet going", 0x55FF55);
            }
            if (t == span[1]) {
                f.sound("block.bell.resonate", 0, 5, 0, 4f, 0.8f);
                f.notice("Be ready to stop...", 0xFFD030);
            }
        }
        for (int[] span : freezes) {
            if (t >= span[0] && t < span[0] + 30) swing = 0.6 * sin((t - span[0]) * 0.5) * (1 - (t - span[0]) / 30f);
            if (t == span[0]) {
                f.sound("block.bell.use", 0, 5, 0, 4f, 0.5f);
                f.sound("block.note_block.basedrum", 0, 3, 0, 3f, 0.6f);
                f.notice("FREEZE! Not one step", 0xFF4040);
            }
            if (t == span[1]) f.notice("Get ready to move...", 0xFFD030);
        }
        f.bone(bell).at(0, 11 - 8 * (1 - rise), 8.5f).rotZ(swing).scale(1.2f);
        Frame.State go = f.bone(green).at(0, 5.4f - 8 * (1 - rise), 8.5f);
        Frame.State stop = f.bone(red).at(0, 5.4f - 8 * (1 - rise), 8.5f);
        boolean soonRed = false;
        for (int i = 0; i < moves.size(); i++) soonRed |= t >= moves.get(i)[1] && t < freezes.get(i)[0];
        if (frozen || soonRed && t % 6 < 3) go.hide();
        else stop.hide();
        if (moving && t % 8 == 0) f.particle("HAPPY_VILLAGER", 0, 0.3f, 0, 30, 5);
        if (frozen && t % 8 == 0) f.dust(0xFF2020, 0, 0.3f, 0, 60, 5, 1.6f);
        if (t == 0) f.sound("block.chain.place", 0, 3, 0, 3f, 0.5f);
        if (t == stage.warn() - 24) f.notice("Obey the bell: green move, red freeze", 0xFFFFFF);
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Stop as soon as a call to move is over, and stay planted through the red
        boolean walk = t < stage.warn() || within(moves, t) || !within(freezes, t) && !within(moves, t - 40);
        for (int[] freeze : freezes) {
            if (t >= freeze[1] && t < freeze[1] + 14) walk = true;
        }
        if (!walk) return Coach.go(me.pos.x, me.pos.z, "Freeze!");
        double a = t * 0.13;
        Coach coach = Coach.go(sin(a) * 1.6f, cos(a) * 1.6f, "Keep moving");
        for (int k = 0; k <= 8; k++) {
            if (!within(moves, t + k)) continue;
            for (int i = 0; i < 3; i++) {
                if (me.distanceXZ(cageX(i, t + k), RAILS[i]) <= 1.0f * stage.size() + 0.9f) {
                    return coach.andSneak().saying("Duck under the cage");
                }
            }
        }
        return coach;
    }
    @Override
    public int immunityTicks() {
        return 20;
    }
}
