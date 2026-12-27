package com.blockforge.chaoscraft.modes.fluffy.attacks.reflex;

import com.blockforge.chaoscraft.api.rig.*;
import com.blockforge.chaoscraft.modes.fluffy.attacks.dodge.FluffyShapes;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * The toys are doing a conga and they have left one place free for you. Keep in it as the line goes round,
 * stops and backs up, and hop on every KICK. Step out of place and somebody dances into you.
 */
final class ToyConga extends Reflex {
    private Bone[] toys;
    private float[] angle;
    private final List<Integer> kicks = new ArrayList<>();
    private float round, offset, spread;
    private int known;

    private float floor() {
        return sized(3.7f);
    }

    @Override
    protected float yard() {
        return floor() * 2 + 1.5f;
    }

    @Override
    public Fence fence(int t) {
        return Fence.ring(0, floor(), floor() - 0.8f, floor() + 0.8f);
    }

    /** Two rings of candy canes, so the dance floor between them can be seen. */
    @Override
    protected void edge(Bone bone) {
        float r = floor();
        for (float radius : new float[]{r - 1.4f, r + 1.4f}) {
            int posts = Math.max(8, Math.round(radius * 2.2f));
            Vector3f last = null;
            for (int i = 0; i <= posts; i++) {
                double a = Math.PI * 2 * i / posts;
                float x = sin(a) * radius, z = r + cos(a) * radius;
                if (i < posts) FluffyShapes.candyCane(bone, x, z, 0.8f, 0.16f);
                Vector3f now = new Vector3f(x, 0.55f, z);
                if (last != null) bone.add(Shapes.beam("pink_wool", last, now, 0.08f).ghost());
                last = now;
            }
        }
    }

    private float[] place(float a) {
        return new float[]{sin(a) * round, round + cos(a) * round};
    }

    @Override
    protected void make() {
        round = floor();
        int length = Math.round(stage.option("length"));
        end = stage.warn() + length + 12;
        float gap = sized(stage.option("gap"));
        float pace = 0.12f * stage.option("pace") * stage.speed() / round;
        int turns = Math.round(stage.option("turns"));
        int every = Math.max(32, beat(stage.option("kick-every")));

        angle = new float[end + 1];
        float a = (float) Math.PI;
        float way = stage.random.nextBoolean() ? 1 : -1;
        int leg = length / (turns + 1);
        for (int t = 0; t <= end; t++) {
            int d = t - stage.warn();
            if (d > 0) {
                boolean stopped = false;
                for (int i = 1; i <= turns; i++) {
                    if (d == i * leg) way = -way;
                    if (d >= i * leg - 14 && d < i * leg) stopped = true;
                }
                if (!stopped) a += way * pace;
            }
            angle[t] = a;
        }
        for (int t = stage.warn() + 36; t < end - 24; t += every) {
            kicks.add(t);
            dangers.add(t, t + 3, new Hit.Sector(0, round, round - 1.4f, round + 1.4f, (float) -Math.PI,
                    (float) Math.PI, 0, 0.55f));
        }

        float half = gap / 2 / round;
        int count = (int) ((Math.PI * 2 * round - gap) / 1.9f) + 1;
        offset = half;
        spread = ((float) (Math.PI * 2) - 2 * half) / (count - 1);
        toys = new Bone[count];
        for (int i = 0; i < count; i++) {
            float from = offset + spread * i;
            dangers.add(stage.warn(), end - 10, t -> {
                // Only just ahead, or a ring of outlines would swamp the free place
                if (t > known) return null;
                float[] at = place(angle[t] + from);
                return new Hit.Circle(at[0], at[1], 0.72f, 0, 2.2f);
            });
            toys[i] = toy(i);
        }
    }

    private Bone toy(int i) {
        Bone b = bone();
        switch (i % 5) {
            case 0 -> {
                FluffyShapes.add(b, "brown_wool", 0, 0.65f, 0, 0.95f, 1.1f, 0.7f);
                FluffyShapes.teddyHead(b, 1.65f, 0.5f, "brown_wool", "stripped_birch_log");
                for (int side = -1; side <= 1; side += 2) {
                    FluffyShapes.add(b, "brown_wool", side * 0.65f, 0.9f, 0.2f, 0.3f, 0.3f, 0.7f);
                }
            }
            case 1 -> FluffyShapes.duck(b, 0.95f);
            case 2 -> FluffyShapes.bunny(b, 1.35f, i % 2 == 0 ? "white_wool" : "light_gray_wool");
            case 3 -> {
                FluffyShapes.add(b, "gray_wool", 0, 0.55f, -0.1f, 0.85f, 0.9f, 0.95f);
                FluffyShapes.catHead(b, 1.4f, 0.48f, "gray_wool", "pink_concrete", "yellow_concrete");
                FluffyShapes.add(b, "gray_wool", 0, 1.2f, -0.65f, 0.18f, 0.9f, 0.18f);
            }
            default -> {
                FluffyShapes.add(b, "white_wool", 0, 0.55f, -0.1f, 0.9f, 0.9f, 1.0f);
                FluffyShapes.dogHead(b, 1.4f, 0.5f, "white_wool", "brown_wool");
                FluffyShapes.add(b, "red_concrete", 0, 0.95f, 0.3f, 0.8f, 0.14f, 0.2f);
            }
        }
        FluffyShapes.add(b, i % 2 == 0 ? "magenta_concrete" : "cyan_concrete", 0, 2.35f, 0, 0.3f, 0.45f, 0.3f);
        return b;
    }

    @Override
    protected void play(int t, Frame f) {
        known = t + 4;
        replan();
        if (t == 4) f.notice("Your place in the conga! Keep in it and hop the KICKS", 0xFFD23F);
        int now = Math.min(end, t);
        float a = angle[now];
        float way = Math.signum(angle[Math.min(end, t + 15)] - a);
        int next = -1;
        for (int kick : kicks) {
            if (kick + 8 > t) {
                next = kick;
                break;
            }
        }
        float kicking = next >= 0 && t >= next && t < next + 8 ? sin(Math.PI * (t - next) / 8f) : 0;
        float rise = smooth(t / 18f);
        for (int i = 0; i < toys.length; i++) {
            float from = offset + spread * i;
            float[] at = place(a + from);
            float facing = (float) (a + from + (way < 0 ? -Math.PI / 2 : Math.PI / 2));
            float hop = 0.16f * Math.abs(sin(t * 0.25 + i * 1.6));
            f.bone(toys[i]).at(at[0], hop - 3 * (1 - rise), at[1]).rotY(facing).rotX(-0.45 * kicking);
        }
        if (t % 4 == 0) {
            float[] mine = place(a);
            ring(f, 0x66FF66, mine[0], 0.12f, mine[1], 0.6f, 10);
        }
        if (t >= stage.warn() && t % 8 == 0) f.sound("block.note_block.banjo", 0, 1, round, 2f, t % 16 == 0 ? 1f : 1.3f);
        if (next >= 0) {
            int left = next - t;
            if (left == 18 || left == 12 || left == 6) {
                f.sound("block.note_block.cow_bell", 0, 2, round, 3f, 0.8f + (18 - left) * 0.03f);
            }
            if (left == 0) {
                f.sound("block.note_block.basedrum", 0, 1, round, 4f, 0.8f);
                f.sound("entity.player.attack.sweep", 0, 0.5f, round, 3f, 1.5f);
                for (int i = 0; i < 20; i++) {
                    double at = Math.PI * 2 * i / 20;
                    f.particle("POOF", sin(at) * round, 0.25f, round + cos(at) * round, 4, 0.5f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        // Right in the middle of the free place as it is this tick: aiming ahead would overrun a narrow one
        float[] to = place(angle[Math.min(end, t)]);
        return timed(t, me, Coach.run(to[0], to[1], "Keep your place"));
    }
}
