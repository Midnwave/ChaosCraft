package com.blockforge.chaoscraft.modes.corruption.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * The command block picks who to delete with a selector. Dummy processes stand about it, each with a ring
 * showing how far out it is. NEAREST: get farther out than enough of them. FURTHEST: get closer in.
 */
public class TargetSelector extends DodgeScript {
    private static final float BX = 0, BZ = 5;

    private int rounds, count, limit, think;
    private Bone block, eye;
    private float[][] from, to;
    private int round = -1;
    private boolean nearest;
    private float edge;
    private int[] doomed = new int[0];

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        count = Math.round(stage.option("dummies"));
        limit = Math.round(stage.option("limit"));
        think = Math.max(Math.max(44, stage.warn() + 10), Math.round(stage.option("think-ticks") / stage.speed()));
        from = new float[count][2];
        to = new float[count][2];
        for (int i = 0; i < count; i++) {
            double a = Sys.TAU * i / count;
            to[i][0] = (float) a;
            to[i][1] = 4;
        }
        block = bone();
        block.add(Sys.box("polished_blackstone", 0, 0.5f, 0, 0.9f, 1f, 0.9f));
        block.add(Sys.box("repeating_command_block", 0, 1.6f, 0, 1.2f, 1.2f, 1.2f));
        eye = bone();
        eye.add(Sys.box("white_concrete", 0, 0, 0, 0.9f, 0.6f, 0.2f));
        eye.add(Sys.box("red_concrete", 0, 0, 0.12f, 0.36f, 0.36f, 0.08f));
        Bone border = bone();
        Sys.border(border, Fence.circle(BX, BZ, 10));
        boundary(border);
    }

    @Override
    public int duration() {
        return 4 + rounds * (think + 18) + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.circle(BX, BZ, 10);
    }

    private float out(Actor actor) {
        return actor.distanceXZ(BX, BZ);
    }

    /** Deals a round that whoever it is aimed at is not yet safe from. */
    private void deal() {
        float d = out(stage.target);
        nearest = d <= 6.5f && (d < 4.5f || stage.random.nextBoolean());
        edge = nearest ? Math.max(3f, Math.min(8.5f, d + 2)) : Math.max(2.5f, Math.min(8f, d - 2));
        float turn = stage.random.nextFloat() * Sys.TAU;
        int first = stage.random.nextInt(count);
        doomed = new int[Math.min(limit, count - 1)];
        for (int i = 0; i < count; i++) {
            int k = (i - first + count) % count;
            boolean chosen = k < doomed.length;
            float r;
            if (nearest) {
                float low = Math.min(edge, d + 0.9f);
                r = chosen ? (k == 0 ? edge : lerp(low, edge, stage.random.nextFloat()))
                        : lerp(edge + 1, Math.max(edge + 1.2f, 9.6f), stage.random.nextFloat());
            } else {
                float high = Math.max(edge, d - 0.9f);
                r = chosen ? (k == 0 ? edge : lerp(edge, high, stage.random.nextFloat()))
                        : lerp(0.9f, Math.max(1f, edge - 1), stage.random.nextFloat());
            }
            if (chosen) doomed[k] = i;
            from[i][0] = to[i][0];
            from[i][1] = to[i][1];
            to[i][0] = turn + Sys.TAU * i / count;
            to[i][1] = r;
        }
    }

    private float[] place(int i, float p) {
        float a = from[i][0] + wrap(to[i][0] - from[i][0]) * p, r = lerp(from[i][1], to[i][1], p);
        return new float[]{BX + sin(a) * r, BZ + cos(a) * r};
    }

    /** True when the selector would pick this player. */
    private boolean selected(Actor actor) {
        float d = out(actor);
        int beyond = 0;
        for (int i = 0; i < count; i++) {
            if (nearest ? to[i][1] < d : to[i][1] > d) beyond++;
        }
        return beyond < doomed.length;
    }

    @Override
    protected void frame(int t, Frame f) {
        int since = t - 4;
        int now = since < 0 ? -1 : since / (think + 18);
        int into = since < 0 ? 0 : since % (think + 18);
        if (now >= 0 && now < rounds && into == 0 && now != round) {
            round = now;
            deal();
            f.notice(nearest ? "@e[sort=nearest,limit=" + doomed.length + "]  GET FARTHER OUT"
                    : "@e[sort=furthest,limit=" + doomed.length + "]  GET CLOSER IN", nearest ? Sys.GOLD : Sys.DATA);
            f.sound("block.note_block.bit", BX, 2, BZ, 3f, nearest ? 1.6f : 0.7f);
        }
        Sys.pose(f, block).at(BX, -3 * (1 - smooth(t / 12f)), BZ).rotY(t * 0.01);
        float look = (float) Math.atan2(stage.target.pos.x - BX, stage.target.pos.z - BZ);
        Sys.pose(f, eye).at(BX + sin(look) * 0.7f, 2.9f + 0.1f * sin(t * 0.2), BZ + cos(look) * 0.7f).rotY(look);
        if (round < 0) return;
        float p = smooth(into / 14f);
        boolean ran = into >= think;
        for (int i = 0; i < count; i++) {
            boolean deleted = false;
            for (int k : doomed) deleted |= ran && k == i;
            float[] at = place(i, p);
            if (!deleted) {
                float yaw = (float) -Math.toDegrees(Math.atan2(BX - at[0], BZ - at[1]));
                f.prop("dummy" + i, "mob:armor_stand", at[0], 0, at[1], yaw, 1.1f);
            }
            if (t % 6 == i % 6 && !ran) {
                float r = lerp(from[i][1], to[i][1], p);
                int dots = Math.min(44, Math.round(r * 5) + 8);
                for (int k = 0; k < dots; k++) {
                    double a = Sys.TAU * k / dots;
                    f.dust(i % 2 == 0 ? Sys.WHITE : Sys.VIRUS, BX + sin(a) * r, 0.12f, BZ + cos(a) * r, 1, 0, 0.8f);
                }
                f.dust(Sys.GOLD, at[0], 2.3f, at[1], 2, 0.05f, 1.4f);
            }
        }
        if (into > think - 24 && into < think && into % 6 == 0) {
            f.sound("block.note_block.hat", BX, 2, BZ, 3f, 1f + (into - think + 24) / 24f);
        }
        if (into == think) {
            f.sound("block.respawn_anchor.deplete", BX, 2, BZ, 3f, 1.2f);
            for (int k : doomed) {
                float[] at = place(k, 1);
                Sys.burst(f, at[0], 1, at[1], 0.6f);
                f.lightning(at[0], 0, at[1]);
            }
            for (Actor actor : stage.actors) {
                if (out(actor) > 14) continue;
                if (t >= stage.warn() && selected(actor)) {
                    f.hit(new Hit.Circle(actor.pos.x, actor.pos.z, 0.05f, -1, 4));
                    f.lightning(actor.pos.x, 0, actor.pos.z);
                } else {
                    f.particle("END_ROD", actor.pos.x, 1, actor.pos.z, 14, 0.4f);
                }
            }
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (round < 0) return Coach.NONE;
        int into = (t - 4) % (think + 18);
        if (into > think || into < 1) return Coach.NONE;
        float d = out(me);
        float want = nearest ? edge + 1.1f : Math.max(0.6f, edge - 1.1f);
        if (nearest ? d > edge + 0.6f : d < edge - 0.6f) return Coach.NONE;
        float ux = d < 0.3f ? 0 : (me.pos.x - BX) / d, uz = d < 0.3f ? -1 : (me.pos.z - BZ) / d;
        return Coach.run(BX + ux * want, BZ + uz * want, nearest ? "Farther out!" : "Closer in!");
    }
}
