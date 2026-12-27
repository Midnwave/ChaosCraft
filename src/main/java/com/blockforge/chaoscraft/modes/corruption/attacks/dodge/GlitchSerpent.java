package com.blockforge.chaoscraft.modes.corruption.attacks.dodge;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * A great serpent of broken blocks side-winds across the yard and back. Jump where its belly drags,
 * walk under where it arches, and never be where its spines stand.
 */
public class GlitchSerpent extends Planned {
    private static final int SEGMENTS = 15;
    private static final float GAP = 1.05f;
    private static final float HALF = 7;
    private static final int LOW = 0, ARCH = 1, SPINE = 2;

    private final Bone[][] looks = new Bone[SEGMENTS][3];
    private Bone head;
    private int passes, length, pause;
    private float speed;
    private int[][] kind;
    private int[] way;

    @Override
    protected void build() {
        passes = Math.round(stage.option("passes"));
        pause = Math.round(stage.option("pause-ticks"));
        speed = 0.24f * stage.speed();
        float start = farOut();
        length = Math.round((start + HALF + 2) / speed) + 8;
        kind = new int[passes][SEGMENTS];
        way = new int[passes];
        int mine = Math.max(0, Math.min(SEGMENTS - 1, Math.round(stage.target.pos.x / GAP + (SEGMENTS - 1) / 2f)));
        for (int p = 0; p < passes; p++) {
            way[p] = (p % 2 == 0) == stage.random.nextBoolean() ? 1 : -1;
            if (p > 0) way[p] = -way[p - 1];
            int last = -1;
            for (int i = 0; i < SEGMENTS; ) {
                int next;
                do next = stage.random.nextInt(3);
                while (next == last);
                last = next;
                for (int run = 2 + stage.random.nextInt(2); run > 0 && i < SEGMENTS; run--) kind[p][i++] = next;
            }
            if (p == 0 && kind[0][mine] == ARCH) kind[0][mine] = LOW;
        }
        float s = stage.size();
        for (int i = 0; i < SEGMENTS; i++) {
            Bone low = bone();
            low.add(Glitch.box(i % 2 == 0 ? "sculk" : "black_concrete", 0, 0.32f, 0, 1.0f, 0.6f, 0.8f * s));
            low.add(Glitch.box("magenta_concrete", 0, 0.66f, 0, 0.5f, 0.1f, 0.5f));
            looks[i][LOW] = low;
            Bone arch = bone();
            arch.add(Glitch.box(i % 2 == 0 ? "sculk" : "purpur_block", 0, 2.6f, 0, 1.08f, 0.6f, 0.8f * s));
            arch.add(Glitch.box("cyan_stained_glass", 0, 2.2f, 0, 0.7f, 0.2f, 0.6f));
            looks[i][ARCH] = arch;
            Bone spine = bone();
            spine.add(Glitch.box("obsidian", 0, 0.5f, 0, 1.0f, 1.0f, 0.85f * s));
            spine.add(Glitch.box("crying_obsidian", 0, 1.35f, 0, 0.6f, 0.9f, 0.55f).rotY(0.4 * i));
            spine.add(Glitch.box("amethyst_block", 0, 2.05f, 0, 0.26f, 0.7f, 0.26f).rotZ(i % 2 == 0 ? 0.25 : -0.25));
            looks[i][SPINE] = spine;
        }
        head = bone();
        Glitch.missing(head, 0, 1.4f, 0, 1.5f);
        head.add(Glitch.box("sea_lantern", 0.4f, 1.7f, 0.8f, 0.3f, 0.25f, 0.1f));
        head.add(Glitch.box("sea_lantern", -0.4f, 1.7f, 0.8f, 0.3f, 0.25f, 0.1f));
        head.add(Glitch.box("bone_block", 0.45f, 0.6f, 0.75f, 0.16f, 0.8f, 0.16f));
        head.add(Glitch.box("bone_block", -0.45f, 0.6f, 0.75f, 0.16f, 0.8f, 0.16f));
        for (int p = 0; p < passes; p++) {
            for (int into = 0; into < length; into++) {
                float zc = way[p] * (-start + speed * into);
                if (Math.abs(zc) > HALF + 1.5f) continue;
                int t = begin(p) + into;
                for (int i = 0; i < SEGMENTS; i++) {
                    if (kind[p][i] == ARCH) continue;
                    float x = x(i), z = zc + bend(i, into);
                    plan(t, 1, kind[p][i] == LOW ? new Hit.Circle(x, z, 0.35f, 0, 0.55f)
                            : new Hit.Circle(x, z, 0.42f, 0, 2.3f));
                }
            }
        }
        yard(Fence.box(0, 0, HALF, HALF));
    }

    /** How far out it starts: nothing reaches the yard before the warning is over. */
    private float farOut() {
        return speed * (stage.warn() + 2) + HALF + 1;
    }

    private int begin(int p) {
        return 4 + p * (length + pause);
    }

    private static float x(int i) {
        return (i - (SEGMENTS - 1) / 2f) * GAP;
    }

    private static float bend(int i, int into) {
        return 0.9f * sin(i * 0.55 + into * 0.05);
    }

    @Override
    public int duration() {
        return begin(passes - 1) + length + 6;
    }

    @Override
    protected void paint(int t, Frame f) {
        for (Bone[] three : looks) for (Bone b : three) f.bone(b).hide();
        f.bone(head).hide();
        int since = t - 4;
        if (since < 0 || since / (length + pause) >= passes) return;
        int p = since / (length + pause), into = since % (length + pause);
        if (into >= length) return;
        float start = farOut();
        float zc = way[p] * (-start + speed * into);
        for (int i = 0; i < SEGMENTS; i++) {
            float z = zc + bend(i, into);
            float rise = smooth(into / 10f) * smooth((length - into) / 8f);
            float slope = (bend(i + 1, into) - bend(i - 1, into)) / (2 * GAP);
            Glitch.pose(f, looks[i][kind[p][i]]).at(x(i), -3 * (1 - rise), z).rotY(-Math.atan(slope));
        }
        Glitch.pose(f, head).at(x(-1) - 0.3f, -3 * (1 - smooth(into / 10f)), zc + bend(-1, into)).rotY(way[p] > 0 ? 0 : Math.PI);
        if (into == 1) {
            f.sound("entity.warden.roar", 0, 2, zc, 2f, 1.5f);
        }
        if (t % 7 == 0) f.sound("block.sculk.step", 0, 0, zc, 3f, 0.6f);
        if (t % 3 == 0) {
            int i = stage.random.nextInt(SEGMENTS);
            f.particle("SCULK_SOUL", x(i), kind[p][i] == ARCH ? 2.6f : 0.4f, zc + bend(i, into), 3, 0.3f);
        }
    }

    /** Each segment keeps its place along the yard: stand in line with an arch, or else hop the belly. */
    @Override
    public Coach coach(int t, Actor me) {
        int since = t - 4;
        if (since < 0 || since / (length + pause) >= passes) return Coach.NONE;
        int p = since / (length + pause), pick = -1;
        float best = 1000;
        for (int i = 0; i < SEGMENTS; i++) {
            if (kind[p][i] == SPINE) continue;
            float away = Math.abs(x(i) - me.pos.x) + (kind[p][i] == ARCH ? 0 : 3);
            if (Math.abs(x(i)) < HALF - 0.2f && away < best) {
                best = away;
                pick = i;
            }
        }
        if (pick < 0) return super.coach(t, me);
        Coach move = Coach.run(x(pick), clampTo(me.pos.z, HALF - 1),
                kind[p][pick] == ARCH ? "Get in line with an arch" : "Hop the dragging belly");
        Actor probe = new Actor(me.id);
        probe.pos.set(me.pos.x + me.velocity.x, 0, me.pos.z + me.velocity.z);
        for (Hit hit : planned(t + 1)) {
            if (hit instanceof Hit.Circle c && c.yMax() < 1 && HitMath.touches(hit, null, probe, java.util.List.of())) {
                return move.andJump();
            }
        }
        return move;
    }

    @Override
    public int immunityTicks() {
        return 12;
    }
}
