package com.blockforge.chaoscraft.modes.chain.attacks.unique;

import com.blockforge.chaoscraft.api.rig.*;

/**
 * Three cages hang over three strips of floor, and their chains cross on the way down to three winches.
 * Two winches are about to be let go. Follow their chains up with your eyes and stand under the cage that
 * is left. The one that spared you is never spared twice.
 */
public class WhichChain extends DodgeScript {
    private static final float[] STRIP = {-3, 0, 3};
    /** Half the width a cage comes down on: the strips leave no gap to stand in. */
    private static final float WINCH = 7.2f, PULLEY = 7.6f, HANG = 4.6f, WIDE = 1.35f;

    private final Bone[] cage = new Bone[3], lamp = new Bone[3];
    private final Bone[][] chain = new Bone[3][], drop = new Bone[3][];
    private Bone works, lines;
    private int[][] perm;
    private int[] safe;
    private int rounds, read;

    @Override
    protected void build() {
        rounds = Math.round(stage.option("rounds"));
        read = Math.max(40, Math.round(stage.option("read-ticks") / stage.speed()));
        perm = new int[rounds][];
        safe = new int[rounds];
        for (int r = 0; r < rounds; r++) {
            // The middle always goes first, and after that the strip that was safe last time
            int doomed = r == 0 ? 1 : safe[r - 1];
            safe[r] = (doomed + 1 + stage.random.nextInt(2)) % 3;
            int[] p = {0, 1, 2};
            do {
                for (int i = 2; i > 0; i--) {
                    int j = stage.random.nextInt(i + 1);
                    int swap = p[i];
                    p[i] = p[j];
                    p[j] = swap;
                }
            } while (p[0] == 0 && p[1] == 1);
            perm[r] = p;
        }
        for (int i = 0; i < 3; i++) {
            cage[i] = bone();
            for (int sx = -1; sx <= 1; sx += 2) {
                for (int k = -2; k <= 2; k++) Irons.box(cage[i], "iron_block", sx * 1.25f, 0.9f, k * 0.8f, 0.14f, 1.8f, 0.14f);
                Irons.box(cage[i], "polished_blackstone", sx * 1.25f, 1.85f, 0, 0.24f, 0.2f, 3.6f);
            }
            for (int k = -2; k <= 2; k++) Irons.box(cage[i], "netherite_block", 0, 1.85f, k * 0.85f, 2.7f, 0.14f, 0.24f);
            chain[i] = Irons.rope(this::bone, 10, 0.2f);
            drop[i] = Irons.rope(this::bone, 3, 0.2f);
            lamp[i] = bone();
            Irons.box(lamp[i], "redstone_lamp", 0, 0, 0, 0.7f, 0.7f, 0.7f).glow(0xFF4040);
        }
        works = bone();
        for (int i = 0; i < 3; i++) {
            Irons.box(works, "polished_blackstone_bricks", STRIP[i], 0.3f, WINCH, 1.4f, 0.6f, 1.0f);
            Irons.box(works, "stripped_spruce_log[axis=x]", STRIP[i], 1.0f, WINCH, 1.1f, 0.7f, 0.7f);
            Irons.box(works, "iron_block", STRIP[i] + 0.75f, 1.3f, WINCH, 0.12f, 0.8f, 0.12f);
            Irons.box(works, "iron_block", STRIP[i], PULLEY, 0, 0.6f, 0.6f, 0.3f);
        }
        Irons.box(works, "dark_oak_planks", 0, PULLEY + 0.5f, 0, 9.6f, 0.4f, 0.4f);
        for (int s = -1; s <= 1; s += 2) Irons.post(works, s * 5.3f, 0, PULLEY + 0.5f, 0.4f);
        lines = bone();
        for (float x : new float[]{-4.5f, -1.5f, 1.5f, 4.5f}) Irons.box(lines, "yellow_concrete", x, 0.03f, 0, 0.12f, 0.05f, 3.6f);
        rail(fence(0));
    }

    private int span() {
        return read + 30;
    }

    private int falls(int r) {
        return stage.warn() + r * span() + read;
    }

    @Override
    public int duration() {
        return stage.warn() + rounds * span() + 10;
    }

    @Override
    public Fence fence(int t) {
        return Fence.box(0, 0, 4.1f, 1.7f);
    }

    private int round(int t) {
        return Math.max(0, Math.min(rounds - 1, (t - stage.warn()) / span()));
    }

    @Override
    protected void frame(int t, Frame f) {
        int r = round(t);
        int left = falls(r) - t;
        float rise = smooth(t / (stage.warn() * 0.8f));
        float sink = -10 * (1 - rise);
        f.bone(works).at(0, sink, 0);
        f.bone(lines).at(0, -0.2f * (1 - rise), 0);
        for (int i = 0; i < 3; i++) {
            boolean doomed = i != safe[r];
            float y = HANG;
            if (doomed && left <= 4 && left > 0) y = HANG * left / 4f;
            else if (doomed && left <= 0 && left > -10) y = 0;
            else if (doomed && left <= -10) y = Math.min(HANG, (-10 - left) * 0.3f);
            float shiver = doomed && left > 0 && left <= 6 ? 0.08f * sin(t * 2.6) : 0;
            f.bone(cage[i]).at(STRIP[i] + shiver, y + sink, 0);
            Irons.stretch(f, drop[i], STRIP[i] + shiver, y + 1.9f + sink, 0, STRIP[i], PULLEY + sink, 0);
            // The tangle: from each winch up to whichever pulley it really holds
            Irons.stretch(f, chain[i], STRIP[i], 1.35f + sink, WINCH - 0.3f, STRIP[perm[r][i]], PULLEY + sink, 0.3f);
            boolean lit = t >= stage.warn() && perm[r][i] != safe[r] && left > -10;
            if (lit) f.bone(lamp[i]).at(STRIP[i], 2.1f + sink, WINCH).rotY(t * 0.1);
            else f.bone(lamp[i]).hide();
            if (doomed && left > 0 && left <= 6 && t % 2 == 0) {
                f.warn(new Hit.Rect(STRIP[i], 0, WIDE, 1.7f, 0, 0, 2.4f), 0xFF4030);
            }
            if (doomed && left <= 0 && left > -3 && t >= stage.warn()) {
                f.hit(new Hit.Rect(STRIP[i], 0, WIDE, 1.9f, 0, 0, 2.4f));
            }
            if (doomed && left == 0) {
                f.sound("block.anvil.land", STRIP[i], 0, 0, 3f, 0.5f);
                f.particle("CAMPFIRE_COSY_SMOKE", STRIP[i], 0.3f, 0, 20, 1.2f);
                f.particle("CRIT", STRIP[i], 0.5f, 0, 20, 1.2f);
            }
        }
        if (left == read && t >= stage.warn()) {
            f.sound("block.chain.place", 0, 3, WINCH, 4f, 0.7f);
            f.sound("block.lever.click", 0, 2, WINCH, 4f, 0.6f);
            f.notice("Follow the lit chains up!", 0xFF6040);
        }
        if (left > 0 && left <= 30 && left % 8 == 0) f.sound("block.note_block.hat", 0, 2, 0, 4f, 1.1f + (30 - left) / 40f);
        if (left == 6) f.sound("block.chain.break", 0, 5, 0, 4f, 0.6f);
        if (left == -3 && r == rounds - 1) {
            for (Actor actor : stage.actors) {
                if (Math.abs(actor.pos.x - STRIP[safe[r]]) < 1.5f) stage.release(actor);
            }
            f.sound("block.note_block.chime", 0, 2, 0, 3f, 1.2f);
        }
    }

    @Override
    public Coach coach(int t, Actor me) {
        if (t < stage.warn()) return Coach.NONE;
        int r = round(t);
        float z = Math.max(-1.4f, Math.min(1.4f, me.pos.z));
        return Coach.run(STRIP[safe[r]], z, "Under the cage that stays");
    }
}
