package com.blockforge.chaoscraft.modes.devilsdream.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

import java.util.List;

import static com.blockforge.chaoscraft.modes.devilsdream.attacks.display.Toys.*;

/**
 * Two of your nightmares want you, and neither will share. Stand between them until both have set
 * their sights, then get out of the way and they run into each other.
 */
final class LetThemFight extends Vigil {
    private static final float RIM = 10.5f;
    private static final int TELL = 28;
    private static final int RUN = 12;
    /** How nearly head on two charges must be to crash. */
    private static final double HEAD_ON = Math.toRadians(138);

    private Bone hound, bull, stars;
    private Bone[] lines;
    private int crashes, stalk, crashed, begins = -1;
    private float width;
    private final float[][] from = new float[2][];
    private final float[][] home = new float[2][];
    private final float[][] old = new float[2][];
    private float aimX, aimZ;
    private boolean locked, meet;

    @Override
    protected void make() {
        crashes = count("crashes");
        stalk = timed(stage.option("stalk-ticks"), 40);
        width = stage.option("charge-width") * Math.max(0.9f, Math.min(1.2f, stage.size()));
        float first = roll(0, TAU);
        home[0] = polar(first, RIM);
        home[1] = polar(first + 1.8f, RIM);
        old[0] = home[0];
        old[1] = home[1];

        hound = bone();
        box(hound, "gray_wool", 0, 1.1f, -0.2f, 1.2f, 1.1f, 2.2f);
        box(hound, "gray_wool", 0, 1.75f, 1.15f, 1.0f, 0.95f, 0.95f);
        box(hound, "black_wool", 0, 1.55f, 1.9f, 0.6f, 0.45f, 0.75f);
        box(hound, "bone_block", 0, 1.3f, 1.95f, 0.55f, 0.12f, 0.65f);
        box(hound, "redstone_block", -0.28f, 1.95f, 1.65f, 0.16f, 0.14f, 0.06f);
        box(hound, "redstone_block", 0.28f, 1.95f, 1.65f, 0.16f, 0.14f, 0.06f);
        beam(hound, "black_wool", -0.35f, 2.15f, 0.95f, -0.45f, 2.75f, 0.8f, 0.26f);
        beam(hound, "black_wool", 0.35f, 2.15f, 0.95f, 0.45f, 2.75f, 0.8f, 0.26f);
        beam(hound, "gray_wool", 0, 1.35f, -1.3f, 0, 2.1f, -2.0f, 0.3f);
        for (int i = -1; i <= 1; i += 2) {
            for (int j = -1; j <= 1; j += 2) box(hound, "black_wool", i * 0.42f, 0.3f, j * 0.75f - 0.2f, 0.3f, 0.65f, 0.35f);
        }
        bull = bone();
        box(bull, "nether_wart_block", 0, 1.35f, -0.2f, 1.7f, 1.5f, 2.3f);
        box(bull, "red_nether_bricks", 0, 1.9f, 0.4f, 1.8f, 0.8f, 1.1f);
        box(bull, "red_nether_bricks", 0, 1.35f, 1.35f, 1.1f, 1.1f, 0.9f);
        box(bull, "shroomlight", -0.3f, 1.6f, 1.82f, 0.18f, 0.14f, 0.05f);
        box(bull, "shroomlight", 0.3f, 1.6f, 1.82f, 0.18f, 0.14f, 0.05f);
        box(bull, "iron_block", 0, 1.05f, 1.85f, 0.45f, 0.16f, 0.1f);
        for (int side = -1; side <= 1; side += 2) {
            beam(bull, "bone_block", side * 0.55f, 1.85f, 1.35f, side * 1.3f, 2.2f, 1.45f, 0.26f);
            beam(bull, "bone_block", side * 1.3f, 2.2f, 1.45f, side * 1.3f, 2.75f, 1.9f, 0.18f);
            for (int j = -1; j <= 1; j += 2) box(bull, "black_wool", side * 0.6f, 0.35f, j * 0.8f - 0.2f, 0.42f, 0.75f, 0.42f);
        }
        stars = bone();
        for (int i = 0; i < 6; i++) {
            float a = TAU * i / 6;
            box(stars, "gold_block", sin(a) * 1.3f, 0, cos(a) * 1.3f, 0.3f, 0.3f, 0.3f);
        }
        lines = bones(2);
        for (Bone line : lines) box(line, "red_stained_glass", 0, 0, 0, 0.18f, 0.05f, 1);
    }

    @Override
    protected int window() {
        return Math.round(crashes * (stalk + TELL + RUN + 36) * stage.speed()) + 150;
    }

    @Override
    protected String task() {
        return "Stand between them, then let them crash";
    }

    @Override
    protected float yardRadius() {
        return 12;
    }

    private int lockAt() {
        return begins + stalk;
    }

    /** New places to hunt from, somewhere the dreamer can get between in time. */
    private void prowl(int t) {
        begins = t;
        locked = false;
        Actor prey = fear().prey();
        float middle = (float) Math.atan2(prey.pos.x, prey.pos.z) + (stage.random.nextBoolean() ? 1 : -1) * roll(1.1f, 2.0f);
        float half = roll(0.8f, 0.95f);
        old[0] = home[0];
        old[1] = home[1];
        home[0] = polar(middle - half, RIM);
        home[1] = polar(middle + half, RIM);
    }

    @Override
    protected void work(int t, Frame f) {
        if (t < stage.warn()) return;
        if (begins < 0 || t >= lockAt() + TELL + RUN + 32) prowl(t);
        if (!locked && t >= lockAt() && lockAt() + TELL + RUN + 4 < deadline()) {
            locked = true;
            Actor prey = fear().prey();
            aimX = prey.pos.x;
            aimZ = prey.pos.z;
            double one = Math.atan2(home[0][0] - aimX, home[0][1] - aimZ);
            double two = Math.atan2(home[1][0] - aimX, home[1][1] - aimZ);
            meet = Math.abs(wrap(one - two)) >= HEAD_ON;
            for (int i = 0; i < 2; i++) {
                from[i] = home[i];
                float[] end = end(i);
                threats.add(new Hit.Lane(from[i][0], from[i][1], end[0], end[1], width, 0, 3), t + TELL, RUN + 2);
            }
            if (meet) threats.add(new Hit.Circle(aimX, aimZ, 2.4f, 0, 3), t + TELL + RUN, 5);
            f.sound("entity.wolf.growl", from[0][0], 1, from[0][1], 4f, 0.5f);
            f.sound("entity.ravager.roar", from[1][0], 1, from[1][1], 4f, 0.8f);
        }
        if (locked && meet && t == lockAt() + TELL + RUN) {
            crashed++;
            fear().soothe(fear().prey());
            f.sound("block.anvil.land", aimX, 1, aimZ, 4f, 0.5f);
            f.particle("EXPLOSION_EMITTER", aimX, 1.5f, aimZ, 2, 0.5f);
            f.particle("CRIT", aimX, 2, aimZ, 40, 1.2f);
        }
    }

    /** Where a charge ends: at the aim when they will crash, else right across the room. */
    private float[] end(int i) {
        float dx = aimX - from[i][0];
        float dz = aimZ - from[i][1];
        float far = Math.max(0.1f, (float) Math.hypot(dx, dz));
        return meet ? new float[]{aimX, aimZ} : within(aimX + dx / far * 9, aimZ + dz / far * 9, RIM);
    }

    @Override
    protected boolean done() {
        return crashed >= crashes;
    }

    @Override
    protected void succeed(Frame f) {
        super.succeed(f);
        fear().sootheAll();
    }

    @Override
    protected void blast(Frame f) {
        super.blast(f);
        fear().frightenAll(f);
    }

    @Override
    protected void scene(int t, Frame f) {
        float rise = smooth(t / 24f);
        Bone[] beasts = {hound, bull};
        hide(f, stars);
        for (int i = 0; i < 2; i++) {
            float x = home[i][0];
            float z = home[i][1];
            float yaw = (float) Math.atan2(-x, -z);
            float pounce = 0;
            if (begins < 0) {
                hide(f, lines[i]);
            } else if (locked && !succeeded()) {
                float[] end = end(i);
                int run = t - lockAt() - TELL;
                float share = clamp01(run / (float) RUN);
                // Stop just short of each other, so both can be seen in the crash
                float[] stop = meet ? new float[]{lerp(end[0], from[i][0], 0.14f), lerp(end[1], from[i][1], 0.14f)} : end;
                x = lerp(from[i][0], stop[0], share);
                z = lerp(from[i][1], stop[1], share);
                yaw = (float) Math.atan2(end[0] - from[i][0], end[1] - from[i][1]);
                pounce = run > 0 && run < RUN ? Math.abs(sin(t * 0.9f)) * 0.4f : 0;
                if (run < RUN) span(f, lines[i], from[i][0], from[i][1], end[0], end[1], 0.08f);
                else hide(f, lines[i]);
                if (run > 0 && run < RUN && t % 2 == 0) f.particle("LARGE_SMOKE", x, 0.6f, z, 6, 0.6f);
                if (!meet) {
                    // Having missed each other they stay where they ran to
                    home[i] = run >= RUN ? end : home[i];
                    if (run >= RUN) {
                        x = end[0];
                        z = end[1];
                    }
                } else if (run >= RUN) {
                    pounce = 0;
                    put(f, stars, aimX, 3.6f, aimZ).rotY(t * 0.3);
                }
            } else {
                // Padding to the new hunting place
                float share = smooth((t - begins) / 20f);
                x = lerp(old[i][0], home[i][0], share);
                z = lerp(old[i][1], home[i][1], share);
                yaw = (float) Math.atan2(stage.target.pos.x - x, stage.target.pos.z - z);
                if (t > lockAt() - 14 && t % 3 == 0) f.particle("ANGRY_VILLAGER", x, 3, z, 2, 0.4f);
                span(f, lines[i], x, z, x + sin(yaw) * 3, z + cos(yaw) * 3, 0.08f);
            }
            put(f, beasts[i], x, pounce - 3.2f * (1 - rise), z).rotY(yaw).scale(big() * 1.15f);
            if (succeeded()) f.bone(beasts[i]).rotZ(PI / 2);
        }
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (begins < 0 || locked) return Coach.NONE;
        return Coach.run((home[0][0] + home[1][0]) / 2, (home[0][1] + home[1][1]) / 2, "Get between them");
    }
}
