package com.blockforge.chaoscraft.modes.corruption.attacks.display;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Egg sacs on web stands. One twitches: that one holds the brood mother. They trade places like cups
 * in a shell game, then she has to be crushed. A wrong sac bursts.
 */
public class BroodSacs extends BlightJob {
    private int count, swaps, swapTicks, shell, real;
    private float[][] slot;
    private int[][] pairs;
    private int[][] where;
    private Bone[] sacs, stands;
    private Bone web;
    private boolean[] gone;
    private int[] burstAt;
    private final Tasks.WeakPoints eggs = new Tasks.WeakPoints();

    @Override
    protected void make() {
        count = Math.round(stage.option("sacs"));
        swaps = Math.round(stage.option("swaps"));
        swapTicks = Math.max(8, ticks(stage.option("swap-ticks")));
        shell = Math.round(stage.option("shell-hits"));
        real = stage.random.nextInt(count);
        slot = new float[count][];
        float turn = stage.random.nextFloat() * 6.283f;
        for (int i = 0; i < count; i++) slot[i] = around(i, count, 6.2f, turn);
        where = new int[swaps + 1][count];
        pairs = new int[swaps][2];
        for (int i = 0; i < count; i++) where[0][i] = i;
        for (int k = 0; k < swaps; k++) {
            int a = k % 2 == 0 ? where[k][real] : stage.random.nextInt(count);
            int b = (a + 1 + stage.random.nextInt(count - 1)) % count;
            pairs[k][0] = a;
            pairs[k][1] = b;
            for (int i = 0; i < count; i++) {
                int s = where[k][i];
                where[k + 1][i] = s == a ? b : s == b ? a : s;
            }
        }
        sacs = new Bone[count];
        stands = new Bone[count];
        gone = new boolean[count];
        burstAt = new int[count];
        web = bone();
        for (int i = 0; i < count; i++) {
            int n = (i + 1) % count;
            web.add(Rot.beam("cobweb", slot[i][0], 2.9f, slot[i][1], slot[n][0], 2.9f, slot[n][1], 0.12f));
            web.add(Rot.beam("stripped_pale_oak_log", slot[i][0] * 1.2f, 0, slot[i][1] * 1.2f,
                    slot[i][0] * 1.18f, 3.1f, slot[i][1] * 1.18f, 0.22f));
        }
        float[] last = slot[where[swaps][real]];
        eggs.add("egg" + real, last[0], 1.3f, last[1], 0.75f, shell);
        for (int i = 0; i < count; i++) {
            stands[i] = bone();
            Rot.disc(stands[i], "muddy_mangrove_roots", 0.9f, 0.3f, 0.15f);
            stands[i].add(Rot.box("cobweb", 0, 0.5f, 0, 1.2f, 0.6f, 1.2f));
            sacs[i] = bone();
            Rot.orb(sacs[i], "ochre_froglight", 0, 1.3f, 0, 0.62f);
            sacs[i].add(Rot.box("cobweb", 0, 1.3f, 0, 1.35f, 1.5f, 1.35f).rotY(0.4));
            for (int k = 0; k < 3; k++) {
                double a = 2.1 * k + i;
                sacs[i].add(Rot.beam("sculk_vein[down=true]", 0, 0.7f, 0, sin(a) * 0.75f, 1.4f, cos(a) * 0.75f, 0.12f));
                sacs[i].add(Rot.box("black_concrete", sin(a) * 0.55f, 1.5f, cos(a) * 0.55f, 0.18f, 0.18f, 0.18f));
            }
        }
    }

    /** The tick the shuffling starts. */
    private int shuffleFrom() {
        return stage.warn() + ticks(20);
    }

    private int settled() {
        return shuffleFrom() + swaps * (swapTicks + 2);
    }

    /** Where a sac is: {x, z, height}. */
    private float[] place(int sac, int t) {
        int since = t - shuffleFrom();
        if (since < 0) return new float[]{slot[where[0][sac]][0], slot[where[0][sac]][1], 0};
        int k = since / (swapTicks + 2);
        if (k >= swaps) return new float[]{slot[where[swaps][sac]][0], slot[where[swaps][sac]][1], 0};
        float p = smooth((since % (swapTicks + 2)) / (float) swapTicks);
        float[] from = slot[where[k][sac]], to = slot[where[k + 1][sac]];
        if (from == to) return new float[]{from[0], from[1], 0};
        boolean first = where[k][sac] == pairs[k][0];
        float bow = sin(p * Math.PI);
        float out = 1 + (first ? 0.3f : -0.3f) * bow;
        return new float[]{lerp(from[0], to[0], p) * out, lerp(from[1], to[1], p) * out, first ? bow * 1.4f : 0};
    }

    @Override
    protected int window() {
        return 40 + swaps * (Math.round(stage.option("swap-ticks")) + 2) + 220;
    }

    @Override
    protected float yardRadius() {
        return 10;
    }

    @Override
    protected String task() {
        return "Watch the sac that twitches. Crush only that one.";
    }

    @Override
    protected void work(int t, Frame f) {
        int every = Math.max(notice() + 8, ticks(56));
        if (t >= stage.warn() && (t - stage.warn()) % every == 0 && t + notice() + 3 < deadline()) {
            int from = stage.random.nextInt(count);
            float[] s = place(from, t);
            float tx = stage.target.pos.x, tz = stage.target.pos.z;
            float dx = tx - s[0], dz = tz - s[1];
            float length = Math.max(0.5f, (float) Math.hypot(dx, dz));
            plan(t + notice(), 3, new Hit.Lane(s[0], s[1], s[0] + dx / length * (length + 4), s[1] + dz / length * (length + 4),
                    1.4f * stage.size(), 0, 2.2f));
            f.sound("entity.spider.ambient", s[0], 1, s[1], 2f, 1.6f);
        }
    }

    @Override
    protected void look(int t, Frame f) {
        hazards(t, f);
        if (!succeeded() && t >= settled() + 2) {
            for (int i = 0; i < count; i++) {
                if (gone[i]) continue;
                float[] p = place(i, t);
                f.target("egg" + i, p[0], 1.3f, p[1], 0.75f);
            }
        }
        float rise = smooth(t / 16f);
        Rot.pose(f, web).at(0, -4 * (1 - rise), 0);
        for (int i = 0; i < count; i++) {
            float[] p = place(i, t);
            Rot.pose(f, stands[i]).at(slot[i][0], -2 * (1 - rise), slot[i][1]);
            if (gone[i] || (i == real && succeeded())) {
                f.bone(sacs[i]).hide();
                continue;
            }
            boolean twitch = i == real && t >= 8 && t < shuffleFrom();
            float swell = twitch ? 1.18f + 0.18f * sin(t * 1.3) : 1 + 0.02f * sin(t * 0.2 + i);
            Rot.pose(f, sacs[i]).at(p[0], p[2] - 3 * (1 - rise), p[1]).scale(swell)
                    .rotZ(twitch ? 0.22 * sin(t * 1.7) : 0);
            if (twitch && t % 2 == 0) {
                f.particle("HEART", p[0], 2.6f, p[1], 1, 0.3f);
                f.dust(Rot.SICK, p[0], 1.4f, p[1], 4, 0.8f, 1.4f);
            }
        }
        if (!succeeded() && t >= stage.warn() && t % 6 == 0) {
            float[] p = place(t / 6 % count, t);
            if (!gone[t / 6 % count]) f.particle("ITEM_SLIME", p[0], 0.8f, p[1], 3, 0.5f);
        }
        if (t == 8) f.sound("entity.zombie.destroy_egg", slot[where[0][real]][0], 1, slot[where[0][real]][1], 2f, 0.6f);
        if (t == shuffleFrom()) f.notice("THEY ARE MOVING", Rot.SICK);
        int since = t - shuffleFrom();
        if (since >= 0 && since < swaps * (swapTicks + 2) && since % (swapTicks + 2) == 0) {
            f.sound("entity.spider.step", 0, 1, 0, 3f, 0.6f);
            f.sound("block.slime_block.step", 0, 1, 0, 2f, 0.8f);
        }
        if (t == settled() + 2) f.sound("block.note_block.bell", 0, 2, 0, 3f, 1.2f);
        for (int i = 0; i < count; i++) {
            if (gone[i] && t == burstAt[i] + notice()) {
                Rot.burst(f, slot[where[swaps][i]][0], 1.2f, slot[where[swaps][i]][1], 1.2f);
                f.sound("entity.zombie.destroy_egg", slot[where[swaps][i]][0], 1, slot[where[swaps][i]][1], 3f, 0.8f);
            }
        }
        if (succeeded() && t == succeededAt()) {
            float[] p = place(real, t);
            Rot.burst(f, p[0], 1.3f, p[1], 1f);
            f.sound("entity.spider.death", p[0], 1, p[1], 3f, 0.6f);
        }
    }

    @Override
    public void onStrike(String id, Actor by) {
        int i = Integer.parseInt(id.substring(3));
        if (i == real) {
            eggs.strike(id, now);
            return;
        }
        if (gone[i]) return;
        gone[i] = true;
        burstAt[i] = now;
        float[] s = slot[where[swaps][i]];
        plan(now + notice(), 3, new Hit.Circle(s[0], s[1], 3.2f * stage.size(), 0, 2.6f));
    }

    @Override
    protected boolean done() {
        return eggs.broken("egg" + real);
    }

    @Override
    protected Coach job(int t, Actor me) {
        if (t < settled() + 2) return Coach.NONE;
        float[] s = slot[where[swaps][real]];
        float length = (float) Math.max(0.5, Math.hypot(s[0], s[1]));
        Coach go = Coach.run(s[0] * (1 - 2f / length), s[1] * (1 - 2f / length), "That one!").lookingAt(s[0], s[1]);
        return me.distanceXZ(s[0], s[1]) <= 3.5f ? go.striking("egg" + real) : go;
    }
}
